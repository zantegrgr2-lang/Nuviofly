const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_nuvio_123";
const BOB_UID = "bob_nuvio_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    displayName: "Alice Streamer",
    email: "alice@example.com",
    photoUrl: "https://example.com/avatar.png",
    volumeBoostPct: 120,
    downmixToStereo: true,
    reduceMotion: false,
    autoplayTrailers: true,
    preferredAudioLang: "English",
    preferredSubtitleLang: "English",
    interfacePreferenceCode: 2,
    homeLayoutCode: 1,
    accentColorCode: 3,
    tmdbApiKey: "",
    lastDeviceName: "Android TV",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLibraryPayload(uid, mediaId, ts) {
  return {
    userId: uid,
    mediaId,
    saved: true,
    seen: false,
    skipped: false,
    rating: "LOVE",
    progressPositionMs: 900000,
    progressDurationMs: 3600000,
    episodeLabel: "S1 · E1 Pilot",
    progressUpdatedAtMs: Date.now() - 1000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSourcePayload(uid, kind, ts) {
  return {
    userId: uid,
    kind,
    name: "Nuviofy Public TV",
    url: "https://example.com/manifest.json",
    descriptionEn: "Public channels",
    recommended: true,
    maxConnections: 2,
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

test("Unauthenticated user: denied read/write across profile, library, and sources", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("library").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sources").get()
  );
});

test("Authenticated owner: valid profile create and partial layout/accent update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update of layout + accent color preserves createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      homeLayoutCode: 4,
      accentColorCode: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field ("Shadow Update")
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range accentColorCode
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accentColorCode: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      homeLayoutCode: 2,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: library create, partial update, list, and @DocumentId rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const libRef = aliceDb.collection("users").doc(ALICE_UID).collection("library");

  await assertSucceeds(libRef.doc("m_12").set(validLibraryPayload(ALICE_UID, 12, created)));
  await assertSucceeds(libRef.get());

  await assertSucceeds(
    libRef.doc("m_12").update({
      saved: false,
      seen: true,
      rating: "LIKE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject writing explicit `id` field when @DocumentId is used
  await assertFails(
    libRef.doc("m_13").set({
      id: "m_13",
      ...validLibraryPayload(ALICE_UID, 13, created),
    })
  );

  // Reject immutable mediaId mutation
  await assertFails(
    libRef.doc("m_12").update({
      mediaId: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: sources create, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const srcRef = aliceDb.collection("users").doc(ALICE_UID).collection("sources");

  await assertSucceeds(srcRef.doc("addon_abc123").set(validSourcePayload(ALICE_UID, "ADDON", created)));
  await assertSucceeds(srcRef.get());
  await assertSucceeds(srcRef.doc("addon_abc123").delete());
});

test("Cross-user isolation: Alice cannot read, list, or write Bob's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobRef = context.firestore().collection("users").doc(BOB_UID);
    await bobRef.set(validProfilePayload(BOB_UID, created));
    await bobRef.collection("library").doc("m_0").set(validLibraryPayload(BOB_UID, 0, created));
    await bobRef.collection("sources").doc("m3u_1").set(validSourcePayload(BOB_UID, "M3U", created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ homeLayoutCode: 0, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("library").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sources").get());
  // Spoofing userId under Alice's own path must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("library")
      .doc("m_1")
      .set(validLibraryPayload(BOB_UID, 1, created))
  );
});
