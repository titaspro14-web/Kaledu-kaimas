const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_player_1";
const BOB_UID = "bob_player_2";
const EVE_UID = "eve_outsider_3";
const ROOM_CODE = "SNIEG7";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validOutfit() {
  return {
    skin: "warm_light",
    hairStyle: "short",
    hairColor: "chestnut",
    hat: "santa",
    topStyle: "sweater",
    topColor: "cranberry",
    bottomStyle: "pants",
    bottomColor: "denim",
    scarf: "gold",
    boots: "brown",
    accessory: "none",
  };
}

function validUserPayload(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Austeja",
    stars: 120,
    treeLevel: 2,
    treeTheme: "classic",
    decorationsPlaced: 2,
    giftsCollected: 0,
    bestSnowballScore: 0,
    bakeryOrdersDone: 0,
    snowmanStage: 1,
    snowmanHat: "top_hat",
    snowmanScarf: "red",
    outfit: validOutfit(),
    unlockedItems: ["hat_santa", "hat_none"],
    activeRoomCode: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validVillagePayload(hostId, ts = new Date(Date.now() - 5000)) {
  return {
    roomCode: ROOM_CODE,
    name: "Ziemos pasaka",
    hostId,
    memberUids: [hostId],
    treeLevel: 3,
    treeTheme: "classic",
    snowmanStage: 1,
    snowmanHat: "top_hat",
    snowmanScarf: "red",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPresencePayload(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Austeja",
    posX: 0.5,
    posZ: 4.5,
    yaw: 0.0,
    outfit: validOutfit(),
    emoteText: "",
    emoteKind: "none",
    emoteSeq: 0,
    throwSeq: 0,
    throwX: 0.0,
    throwZ: 0.0,
    throwYaw: 0.0,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are blocked from all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
  await assertFails(db.collection("villages").doc(ROOM_CODE).get());
  await assertFails(db.collection("villages").get());
  await assertFails(
    db
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("players")
      .doc(ALICE_UID)
      .get()
  );
});

test("User profile: owner create, partial updates, and strict bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Wardrobe update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      outfit: { ...validOutfit(), hat: "elf" },
      unlockedItems: ["hat_santa", "hat_none", "hat_elf"],
      stars: 80,
      updatedAt: now,
    })
  );

  // Progress update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stars: 140,
      treeLevel: 5,
      decorationsPlaced: 5,
      treeTheme: "golden",
      updatedAt: now,
    })
  );

  // Room switch update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRoomCode: ROOM_CODE,
      updatedAt: now,
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: now,
    })
  );

  // Reject list on /users
  await assertFails(aliceDb.collection("users").get());

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: now,
    })
  );

  // Reject ghost field on create (including @DocumentId 'id')
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserPayload(BOB_UID),
      id: BOB_UID,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserPayload(BOB_UID),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(validUserPayload(BOB_UID, new Date(Date.now() + 120000)))
  );

  // Reject mixing disallowed update action keys (e.g. outfit + activeRoomCode)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      outfit: validOutfit(),
      activeRoomCode: "",
      updatedAt: now,
    })
  );
});

test("Village room: create, filtered list, join, co-op decorate, leave, host delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 1500);

  // Create
  await assertSucceeds(
    aliceDb
      .collection("villages")
      .doc(ROOM_CODE)
      .set(validVillagePayload(ALICE_UID))
  );

  // Filtered list matches Kotlin query; unfiltered list fails
  await assertSucceeds(
    aliceDb
      .collection("villages")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(aliceDb.collection("villages").get());

  // Bob looks up room by exact 6-char code and joins
  await assertSucceeds(bobDb.collection("villages").doc(ROOM_CODE).get());
  await assertSucceeds(
    bobDb.collection("villages").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: now,
    })
  );

  // Outsider Eve cannot decorate or rename
  await assertFails(
    eveDb.collection("villages").doc(ROOM_CODE).update({
      treeLevel: 10,
      updatedAt: now,
    })
  );

  // Member Bob CAN co-op decorate the tree
  await assertSucceeds(
    bobDb.collection("villages").doc(ROOM_CODE).update({
      treeLevel: 8,
      treeTheme: "icy",
      updatedAt: now,
    })
  );

  // Member Bob CANNOT rename or delete host's room
  await assertFails(
    bobDb.collection("villages").doc(ROOM_CODE).update({
      name: "Bob's",
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("villages").doc(ROOM_CODE).delete());

  // Bob can remove only himself
  await assertSucceeds(
    bobDb.collection("villages").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID],
      updatedAt: now,
    })
  );

  // Host can rename and delete
  await assertSucceeds(
    aliceDb.collection("villages").doc(ROOM_CODE).update({
      name: "Sniego slenis",
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("villages").doc(ROOM_CODE).delete());
});

test("Player presence: member direct get allowed, list denied, self-write only", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("villages").doc(ROOM_CODE).set({
      ...validVillagePayload(ALICE_UID),
      memberUids: [ALICE_UID, BOB_UID],
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const alicePres = aliceDb
    .collection("villages")
    .doc(ROOM_CODE)
    .collection("players")
    .doc(ALICE_UID);

  await assertSucceeds(alicePres.set(validPresencePayload(ALICE_UID)));

  // Move update
  await assertSucceeds(
    alicePres.update({ posX: 2.0, posZ: -1.5, yaw: 1.2, updatedAt: now })
  );

  // Emote update
  await assertSucceeds(
    alicePres.update({
      emoteText: "Labas!",
      emoteKind: "wave",
      emoteSeq: 1,
      updatedAt: now,
    })
  );

  // Snowball throw update
  await assertSucceeds(
    alicePres.update({
      throwSeq: 1,
      throwX: 2.0,
      throwZ: -1.5,
      throwYaw: 1.2,
      updatedAt: now,
    })
  );

  // Member Bob can direct-get Alice's presence, cannot list or overwrite
  await assertSucceeds(
    bobDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("players")
      .doc(ALICE_UID)
      .get()
  );
  await assertFails(
    bobDb.collection("villages").doc(ROOM_CODE).collection("players").get()
  );
  await assertFails(
    bobDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("players")
      .doc(ALICE_UID)
      .update({ posX: 10, posZ: 10, yaw: 0, updatedAt: now })
  );

  // Outsider Eve cannot read or write presence
  await assertFails(
    eveDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("players")
      .doc(ALICE_UID)
      .get()
  );
  await assertFails(
    eveDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("players")
      .doc(EVE_UID)
      .set(validPresencePayload(EVE_UID))
  );
});

test("Village gifts: member send, recipient scoped list & delete claim, no self-gift", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("villages").doc(ROOM_CODE).set({
      ...validVillagePayload(ALICE_UID),
      memberUids: [ALICE_UID, BOB_UID],
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Self-gift rejected
  await assertFails(
    aliceDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("gifts")
      .doc("g_self")
      .set({
        roomCode: ROOM_CODE,
        senderId: ALICE_UID,
        senderName: "Austeja",
        recipientId: ALICE_UID,
        message: "Sau",
        starsAmount: 15,
        boxColor: "red",
        createdAt: now,
      })
  );

  // Alice sends gift to Bob
  await assertSucceeds(
    aliceDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("gifts")
      .doc("g_1")
      .set({
        roomCode: ROOM_CODE,
        senderId: ALICE_UID,
        senderName: "Austeja",
        recipientId: BOB_UID,
        message: "Linksmu Kaledu!",
        starsAmount: 20,
        boxColor: "gold",
        createdAt: now,
      })
  );

  // Recipient Bob can list own gifts; unfiltered list fails; Eve denied
  await assertSucceeds(
    bobDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("gifts")
      .where("recipientId", "==", BOB_UID)
      .get()
  );
  await assertFails(
    bobDb.collection("villages").doc(ROOM_CODE).collection("gifts").get()
  );
  await assertFails(
    eveDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("gifts")
      .doc("g_1")
      .get()
  );

  // Alice cannot delete Bob's gift; Bob claims by deleting
  await assertFails(
    aliceDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("gifts")
      .doc("g_1")
      .delete()
  );
  await assertSucceeds(
    bobDb
      .collection("villages")
      .doc(ROOM_CODE)
      .collection("gifts")
      .doc("g_1")
      .delete()
  );
});
