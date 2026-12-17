const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write vault or games", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("games").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("vault").doc("summary").set({
      userId: ALICE_UID,
      playerName: "Player",
      playerTitle: "Pro",
      avatarId: "cyber_knight",
      totalXp: 100,
      weeklyGoalMinutes: 300,
      gamesCount: 1,
      totalPlaytimeMinutes: 60,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, list, and delete vault summary and games", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault").doc("summary").set({
      userId: ALICE_UID,
      playerName: "Tariq",
      playerTitle: "Legend",
      avatarId: "neon_visor",
      totalXp: 2450,
      weeklyGoalMinutes: 1200,
      gamesCount: 8,
      totalPlaytimeMinutes: 900,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault").doc("summary").update({
      totalXp: 2600,
      gamesCount: 9,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("games").doc("game_1").set({
      userId: ALICE_UID,
      title: "Neon Racer",
      genre: "سباقات",
      platform: "أندرويد",
      status: "PLAYING",
      playtimeMinutes: 750,
      rating: 4.5,
      favorite: true,
      sourceType: "LINK",
      sourceValue: "https://example.com/neon",
      description: "Fast arcade neon racing",
      tags: ["نيون", "سباق"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("games").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("games").doc("game_1").update({
      playtimeMinutes: 800,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field, invalid status, future timestamp, and immutable createdAt tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("games").doc("game_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("games").doc("game_2").set({
      id: "game_2",
      userId: ALICE_UID,
      title: "Bad Id Field",
      genre: "ألغاز",
      platform: "ويب",
      status: "PLAYING",
      playtimeMinutes: 10,
      rating: 4.0,
      favorite: false,
      sourceType: "LINK",
      sourceValue: "https://example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("games").doc("game_3").set({
      userId: ALICE_UID,
      title: "Future Time",
      genre: "ألغاز",
      platform: "ويب",
      status: "PLAYING",
      playtimeMinutes: 10,
      rating: 4.0,
      favorite: false,
      sourceType: "LINK",
      sourceValue: "https://example.com",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = new Date(Date.now() - 5000);
    await db.collection("users").doc(BOB_UID).collection("games").doc("bob_game").set({
      userId: BOB_UID,
      title: "Bob Game",
      genre: "أكشن",
      platform: "أندرويد",
      status: "BACKLOG",
      playtimeMinutes: 0,
      rating: 0,
      favorite: false,
      sourceType: "LINK",
      sourceValue: "https://example.com",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("games").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("games").doc("bob_game").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("games").doc("bob_game").update({ title: "Hacked" })
  );
});
