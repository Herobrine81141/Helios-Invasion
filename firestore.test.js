const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_helios_1";
const BOB_UID = "bob_helios_2";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles, chat, or matches", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("global_chat").where("scope", "==", "global").get());
  await assertFails(db.collection("matches").where("publicMatch", "==", true).get());
});

test("User profile PII isolation and 7-day displayName change cooldown", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "VanelLeader",
      email: "alice@example.com",
      level: 1,
      xp: 0,
      wins: 0,
      losses: 0,
      eliminations: 0,
      preferredTeam: "humans",
      preferredCharacterId: "vanel",
      preferredHumanWeaponId: "h_m4a4",
      preferredAlienWeaponId: "a_aegis_4",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or mutate Alice's private profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: now }));

  // First name change succeeds (no previous lastNameChangeAt)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "VanelPrime",
      lastNameChangeAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Second name change immediately after fails (7-day cooldown!)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "VanelTooSoon",
      lastNameChangeAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Level above 80 rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      level: 81,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Global chat enforces author identity and scope filter", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("global_chat").doc("msg_1").set({
      scope: "global",
      userId: ALICE_UID,
      senderName: "VanelLeader",
      senderLevel: 5,
      team: "humans",
      text: "Squad up on Outpost Helios!",
      createdAt: now,
    })
  );

  // Spoofed author rejected
  await assertFails(
    bobDb.collection("global_chat").doc("msg_2").set({
      scope: "global",
      userId: ALICE_UID,
      senderName: "Fake",
      senderLevel: 1,
      team: "aliens",
      text: "Spoof",
      createdAt: now,
    })
  );

  // Filtered global query succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("global_chat").where("scope", "==", "global").get());
  await assertFails(bobDb.collection("global_chat").get());
});

test("Matches enforce Outpost Helios map, terminal state lock, and player sync", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").set({
      hostId: ALICE_UID,
      publicMatch: true,
      mapName: "Outpost Helios",
      status: "waiting",
      satelliteState: "none",
      satelliteSite: "",
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob joins waiting match
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob syncs player state
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").collection("players").doc(BOB_UID).set({
      matchId: "match_1",
      matchVisibility: "public",
      userId: BOB_UID,
      displayName: "NanosPlayer",
      level: 10,
      team: "aliens",
      characterId: "nanos",
      weaponId: "a_valkyr_47",
      hp: 100,
      maxHp: 100,
      alive: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Victory locks terminal state
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").update({
      status: "aliens_win",
      satelliteState: "detonated",
      satelliteSite: "A",
      winnerTeam: "aliens",
      winReason: "Aliens INVADED!",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertFails(
    aliceDb.collection("matches").doc("match_1").update({
      status: "active",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
