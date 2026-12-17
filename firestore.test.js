const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write profiles, saved tracks, or albums", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_tracks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("albums").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Guest",
      themePreset: "SPOTIFY_GREEN",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and partially update UserProfile; rejects ghost fields and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      themePreset: "SPOTIFY_GREEN",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themePreset: "SPICETIFY_VIOLET",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themePreset: "CYBER_CYAN",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can CRUD saved_tracks and albums matching Kotlin payloads; cross-user access fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create saved track (no @DocumentId 'id' key, nulls omitted)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_tracks")
      .doc("track_abc_1")
      .set({
        userId: ALICE_UID,
        title: "Brazilian Phonk",
        artist: "DJ Aura",
        genre: "Phonk",
        durationMs: 145000,
        sourceType: "ONLINE_AUDIUS",
        sourceUri: "https://api.audius.co/v1/tracks/123/stream?app_name=VibeAura",
        externalId: "123",
        defaultCoverKey: "energy",
        accentHex: 0xff1db954,
        liked: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject writing explicit 'id' field when @DocumentId is used
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_tracks")
      .doc("track_abc_2")
      .set({
        id: "track_abc_2",
        userId: ALICE_UID,
        title: "Invalid ID",
        artist: "Tester",
        genre: "Pop",
        durationMs: 100000,
        sourceType: "ONLINE_CATALOG",
        sourceUri: "https://example.com/song.mp3",
        defaultCoverKey: "chill",
        accentHex: 0xff1db954,
        liked: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List owned saved_tracks succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_tracks").get()
  );

  // Partial update liked status
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_tracks")
      .doc("track_abc_1")
      .update({
        liked: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Create custom album
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("albums")
      .doc("album_1")
      .set({
        userId: ALICE_UID,
        name: "TikTok Phonk Mix",
        description: "Gym & Driving",
        defaultCoverKey: "night",
        accentHex: 0xff8b5cf6,
        trackKeys: ["track_abc_1"],
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user read/write/list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_tracks").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("albums")
      .doc("album_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("albums")
      .doc("album_1")
      .delete()
  );
});
