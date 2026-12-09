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

test("Unauthenticated user: cannot read or write profiles, playlists, or tracks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .set({
        userId: ALICE_UID,
        name: "Unauthorized",
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Authenticated owner: user profile create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      audioBackendUrl: "https://api.example.com/mp3?v={videoId}",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject root users list query
  await assertFails(aliceDb.collection("users").get());
});

test("Authenticated owner: playlist create, list, partial update, and security guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_chill")
      .set({
        userId: ALICE_UID,
        name: "Late Night Synth",
        description: "Synced from web app",
        trackCount: 0,
        createdAt: past,
        updatedAt: past,
      })
  );

  // Owner list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_chill")
      .update({
        name: "Late Night Synthwave",
        trackCount: 1,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_chill")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject @DocumentId 'id' key inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_bad")
      .set({
        id: "pl_bad",
        userId: ALICE_UID,
        name: "Invalid",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Reject ghost field (Shadow Update)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_chill")
      .update({
        isAdminVerified: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_future")
      .set({
        userId: ALICE_UID,
        name: "Future Playlist",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Reject cross-user list & get
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_chill")
      .get()
  );
});

test("Authenticated owner: track create (with Parent Gate), web null optional fields, partial update, and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Parent Gate: track creation without parent playlist must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("missing_pl")
      .collection("tracks")
      .doc("trk_orphan")
      .set({
        userId: ALICE_UID,
        playlistId: "missing_pl",
        title: "Orphan Song",
        youtubeUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Create parent playlist first
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .set({
        userId: ALICE_UID,
        name: "Web Mix",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Create track with MP3 audioUrl (web backend converted)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .collection("tracks")
      .doc("trk_1")
      .set({
        userId: ALICE_UID,
        playlistId: "pl_1",
        title: "Midnight City",
        artist: "M83",
        youtubeUrl: "https://www.youtube.com/watch?v=dX3k_QDnzHE",
        youtubeVideoId: "dX3k_QDnzHE",
        audioUrl: "https://cdn.example.com/audio/dX3k_QDnzHE.mp3",
        thumbnailUrl: "https://i.ytimg.com/vi/dX3k_QDnzHE/hqdefault.jpg",
        durationSec: 243,
        orderIndex: 0,
        status: "ready",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Create track with explicit null optional fields (common in JS web apps)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .collection("tracks")
      .doc("trk_2")
      .set({
        userId: ALICE_UID,
        playlistId: "pl_1",
        title: "YouTube Link Only",
        artist: null,
        youtubeUrl: "https://youtu.be/aqz-KE-bpKQ",
        youtubeVideoId: "aqz-KE-bpKQ",
        audioUrl: null,
        status: "youtube_only",
        createdAt: past,
        updatedAt: past,
      })
  );

  // List tracks succeeds for owner, fails for Bob
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .collection("tracks")
      .orderBy("orderIndex", "asc")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .collection("tracks")
      .get()
  );

  // Partial update when web backend finishes MP3 conversion
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .collection("tracks")
      .doc("trk_2")
      .update({
        audioUrl: "https://cdn.example.com/audio/aqz-KE-bpKQ.mp3",
        status: "ready",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject invalid status enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .collection("tracks")
      .doc("trk_2")
      .update({
        status: "hacked_status",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});
