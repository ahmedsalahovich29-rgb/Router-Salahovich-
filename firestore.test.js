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
const ADMIN_UID = "admin_ahmed";
const ADMIN_EMAIL = "ahmed.salahovich29@gmail.com";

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

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("app_stats").doc("summary").get());
  await assertFails(db.collection("app_releases").doc("latest").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("install_registry").doc(ALICE_UID).set({
      userId: ALICE_UID,
      appVersionCode: 1,
      deviceModel: "Pixel",
      installedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update own profile; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      appVersionCode: 1,
      appVersionName: "1.0.0",
      deviceModel: "Samsung S24",
      preferredLanguage: "ar",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user get/update denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hack" }));

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Atomic first-time install increments app_stats/summary exactly once", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // First user creates install_registry + summary(totalUsers=1) atomically
  const batch1 = aliceDb.batch();
  batch1.set(aliceDb.collection("install_registry").doc(ALICE_UID), {
    userId: ALICE_UID,
    appVersionCode: 1,
    deviceModel: "Pixel 8",
    installedAt: now,
  });
  batch1.set(aliceDb.collection("app_stats").doc("summary"), {
    totalUsers: 1,
    updatedAt: now,
  });
  await assertSucceeds(batch1.commit());

  // Alice cannot increment again or spoof totalUsers
  await assertFails(
    aliceDb.collection("app_stats").doc("summary").update({
      totalUsers: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob increments by +1 atomically with his own install_registry entry
  const batch2 = bobDb.batch();
  batch2.set(bobDb.collection("install_registry").doc(BOB_UID), {
    userId: BOB_UID,
    appVersionCode: 1,
    deviceModel: "Xiaomi 14",
    installedAt: new Date(Date.now() - 500),
  });
  batch2.update(bobDb.collection("app_stats").doc("summary"), {
    totalUsers: 2,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(batch2.commit());

  // Standalone spoof without install_registry fails
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  await assertFails(
    charlieDb.collection("app_stats").doc("summary").update({
      totalUsers: 99,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Only verified admin can publish app_releases/latest; spoofed email denied", async () => {
  const userDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const payload = {
    versionCode: 2,
    versionName: "1.1.0",
    changelogAr: "إضافة دعم جديد للراوترات وتحسين السرعة",
    changelogEn: "Added new router support and speed improvements",
    downloadUrl: "https://ais-pre-dyxiw47wk7bd6p5idzrth3-468840643866.europe-west1.run.app",
    forceUpdate: false,
    publishedBy: ADMIN_UID,
    updatedAt: new Date(Date.now() - 1000),
  };

  await assertFails(userDb.collection("app_releases").doc("latest").set({ ...payload, publishedBy: ALICE_UID }));
  await assertFails(spoofDb.collection("app_releases").doc("latest").set({ ...payload, publishedBy: "spoof_uid" }));
  await assertSucceeds(adminDb.collection("app_releases").doc("latest").set(payload));
  await assertSucceeds(userDb.collection("app_releases").doc("latest").get());
  await assertFails(adminDb.collection("app_releases").doc("latest").update({
    downloadUrl: "http://insecure.example.com/app.apk",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Router aliases are strictly owner-scoped and allowlist queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("router_aliases").doc("mac_aabb").set({
      userId: ALICE_UID,
      macHash: "aabbccdd1122",
      customName: "موبايل أحمد",
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("router_aliases").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("router_aliases").get());
});
