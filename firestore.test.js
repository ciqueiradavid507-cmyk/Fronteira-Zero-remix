const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, now) {
  return {
    userId: uid,
    callsign: "VULTURE",
    operatorId: "VULTURE",
    equippedWeaponId: "M4A1",
    xp: 0,
    level: 1,
    points: 0,
    totalKills: 0,
    missionsCompleted: 0,
    unlockedCampaignPhase: 1,
    cityCredits: 500,
    cityDeliveries: 0,
    cityJobsCompleted: 0,
    guildId: "",
    founderSealUnlocked: false,
    soundEnabled: true,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
  await assertFails(unauth.collection("guilds").doc("FZ-ALPHA").get());
  await assertFails(unauth.collection("guilds").where("memberUids", "array-contains", ALICE_UID).get());
});

test("Owner can create and partially update profile, loadouts, recruits, and records; cross-user blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Create profile
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created)));

  // Bob cannot read or overwrite Alice's profile
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ xp: 999, updatedAt: updated }));

  // Alice partial update succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      cityCredits: 850,
      cityDeliveries: 1,
      cityJobsCompleted: 1,
      updatedAt: updated,
    })
  );

  // Reject ghost field, future timestamp, or immutable createdAt change
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      points: 500,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Subcollections: loadouts, recruits, records
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("loadouts").doc("M4A1").set({
      weaponId: "M4A1",
      opticLevel: 0,
      barrelLevel: 0,
      magazineLevel: 0,
      killsWithWeapon: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("loadouts").doc("M4A1").update({
      opticLevel: 1,
      updatedAt: updated,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("loadouts").get());

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("recruits").doc("recruit-1").set({
      fullName: "Lucas Lima",
      codeId: "FZ-RG-0104",
      roleName: "VIGIA",
      physicalPassed: true,
      shootingPassed: true,
      activityStatus: "VIGILÂNCIA DO PERÍMETRO",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("recruits").get());

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("records").doc("rec-1").set({
      modeName: "MODO INDEPENDENTE",
      modeCode: "07",
      difficultyName: "REGULAR",
      phaseId: 0,
      weaponUsed: "M4A1",
      victory: true,
      kills: 0,
      durationSeconds: 95,
      xpEarned: 120,
      summaryText: "Entrega urbana concluída",
      createdAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("records").doc("rec-1").update({ kills: 99 })
  );
});

test("Guilds: owner create, member join, filtered query succeeds, unfiltered query fails", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("guilds").doc("FZ-ALPHA").set({
      name: "Vanguarda Cinzas",
      tag: "VGC",
      bannerColor: "AMBER",
      emblemTier: 1,
      ownerUid: ALICE_UID,
      memberUids: [ALICE_UID],
      totalScore: 100,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered query aligned with rules succeeds
  await assertSucceeds(
    alice.collection("guilds").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Unfiltered list query fails
  await assertFails(bob.collection("guilds").get());

  // Bob can look up by ID and join by adding only himself to memberUids
  await assertSucceeds(bob.collection("guilds").doc("FZ-ALPHA").get());
  await assertSucceeds(
    bob.collection("guilds").doc("FZ-ALPHA").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: updated,
    })
  );

  // Bob cannot rename Alice's guild or change ownerUid
  await assertFails(
    bob.collection("guilds").doc("FZ-ALPHA").update({
      name: "Hijacked",
      updatedAt: updated,
    })
  );
  await assertFails(
    bob.collection("guilds").doc("FZ-ALPHA").update({
      ownerUid: BOB_UID,
      updatedAt: updated,
    })
  );
});
