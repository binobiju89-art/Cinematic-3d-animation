const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_studio_1";
const BOB_UID = "bob_studio_2";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function sampleProject(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Neon City Trailer",
    type: "VIDEO",
    aspectRatio: "LANDSCAPE",
    resolution: "FHD_1080",
    durationSec: 15,
    thumbnailKey: "neon_city",
    promptSummary: "Rainy neon alley dolly shot",
    styleName: "Realistic Cinematic",
    clips: [
      {
        id: "clip_1",
        title: "Opening",
        type: "VIDEO",
        startMs: 0,
        durationMs: 5000,
        textContent: "",
        volume: 1.0,
        speed: 1.0,
        transition: "FADE",
        filter: "CINEMATIC",
        brightness: 0.0,
        contrast: 1.0,
        saturation: 1.0,
        rotationDeg: 0.0,
        scale: 1.0,
        subtitleFlag: false,
      },
    ],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write studio collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(db.doc(`users/${ALICE_UID}/projects/proj_1`).set(sampleProject(ALICE_UID)));
  await assertFails(db.collection(`users/${ALICE_UID}/history`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/audioClips`).get());
  await assertFails(db.doc(`users/${ALICE_UID}/usage/2026-12-25`).get());
});

test("Owner can create, read, list, update, and delete project; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).set(sampleProject(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      title: "Neon City Final Cut",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.doc(`users/${ALICE_UID}/projects/proj_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/projects/proj_1`).delete());

  // Reject ghost field / @DocumentId `id` / immutable createdAt / future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_2`).set(sampleProject(ALICE_UID, { id: "proj_2" }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_3`).set(
      sampleProject(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).delete());
});

test("History is immutable append-only per owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.doc(`users/${ALICE_UID}/history/hist_1`);

  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      title: "Ad Script Draft",
      kind: "AD_SCRIPT",
      status: "DRAFT_READY",
      detail: "Generated via Gemini AI Logic",
      createdAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(docRef.update({ status: "TAMPERED" }));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/history`).get());
  await assertSucceeds(docRef.delete());
});

test("Audio clips and daily usage validate bounds and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/audioClips/rec_1`).set({
      userId: ALICE_UID,
      title: "Voice Take 1",
      kind: "RECORDING",
      filePath: "/data/user/0/app/files/recordings/take1.m4a",
      durationMs: 4200,
      notes: "AAC recording",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/audioClips/rec_2`).set({
      userId: ALICE_UID,
      title: "Invalid kind",
      kind: "UNKNOWN",
      filePath: "/tmp/a.m4a",
      durationMs: 1000,
      notes: "",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/usage/2026-12-25`).set({
      userId: ALICE_UID,
      aiDraftsUsed: 1,
      videoJobsQueued: 0,
      adScriptsUsed: 0,
      audioRendersUsed: 0,
      exportsUsed: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/usage/2026-12-25`).update({
      aiDraftsUsed: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/usage/2026-12-25`).update({
      aiDraftsUsed: -1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
