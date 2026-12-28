const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_worker_1";
const BOB_UID = "bob_customer_2";
const ADMIN_UID = "admin_user_3";
const ADMIN_EMAIL = "mdyafes09@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function makeWorkerPayload(overrides = {}) {
  const now = pastDate(5000);
  return {
    ownerUid: ALICE_UID,
    name: "Karim Electrician",
    categoryId: "electrician",
    areaId: "dhaka_mirpur",
    phone: "01712345678",
    whatsapp: "01712345678",
    experienceYears: 6,
    rateText: "300 BDT visit",
    bio: "Home wiring, IPS, and ceiling fan expert.",
    availableToday: true,
    hasPhoto: false,
    status: "pending",
    avgRating: 0,
    reviewCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  await assertFails(unauth.collection("workers").where("status", "==", "approved").get());
  await assertFails(unauth.collection("workers").doc("w1").set(makeWorkerPayload()));
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("reports").doc("r1").get());
});

test("Worker profile lifecycle: pending on create, cannot self-approve or tamper rating", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Cannot self-approve on create
  await assertFails(
    aliceDb.collection("workers").doc("w_bad").set(makeWorkerPayload({ status: "approved" }))
  );

  // Cannot set fake rating on create
  await assertFails(
    aliceDb.collection("workers").doc("w_bad2").set(makeWorkerPayload({ avgRating: 5, reviewCount: 10 }))
  );

  // Cannot write extra ghost field (including @DocumentId 'id')
  await assertFails(
    aliceDb.collection("workers").doc("w_bad3").set(makeWorkerPayload({ id: "w_bad3" }))
  );

  // Valid pending worker creation succeeds
  await assertSucceeds(
    aliceDb.collection("workers").doc("w1").set(makeWorkerPayload())
  );

  // Other user cannot read pending worker
  await assertFails(bobDb.collection("workers").doc("w1").get());

  // Owner can read own pending worker
  await assertSucceeds(aliceDb.collection("workers").doc("w1").get());
  await assertSucceeds(
    aliceDb.collection("workers").where("ownerUid", "==", ALICE_UID).get()
  );

  // Owner cannot self-approve via update
  await assertFails(
    aliceDb.collection("workers").doc("w1").update({
      status: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Owner cannot tamper rating via update
  await assertFails(
    aliceDb.collection("workers").doc("w1").update({
      avgRating: 4.9,
      updatedAt: pastDate(500),
    })
  );

  // Owner can toggle availableToday
  await assertSucceeds(
    aliceDb.collection("workers").doc("w1").update({
      availableToday: false,
      updatedAt: pastDate(500),
    })
  );

  // Unverified spoofed admin email cannot approve
  const spoofAdmin = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(
    spoofAdmin.collection("workers").doc("w1").update({
      status: "approved",
      updatedAt: pastDate(400),
    })
  );

  // Verified admin approves worker
  await assertSucceeds(
    adminDb.collection("workers").doc("w1").update({
      status: "approved",
      updatedAt: pastDate(300),
    })
  );

  // Now Bob can read & query approved workers
  await assertSucceeds(bobDb.collection("workers").doc("w1").get());
  await assertSucceeds(
    bobDb.collection("workers").where("status", "==", "approved").get()
  );

  // Bob cannot edit Alice's worker
  await assertFails(
    bobDb.collection("workers").doc("w1").update({
      bio: "Hacked",
      updatedAt: pastDate(200),
    })
  );
});

test("Worker photo enforces JPEG Base64 data URI, size limit, and owner-only write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("workers").doc("w1").set(makeWorkerPayload({ status: "approved" }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const validUri = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/";

  // Bob cannot upload Alice's photo
  await assertFails(
    bobDb.collection("worker_photos").doc("w1").set({
      ownerUid: BOB_UID,
      photoDataUri: validUri,
      updatedAt: pastDate(1000),
    })
  );

  // Invalid format rejected
  await assertFails(
    aliceDb.collection("worker_photos").doc("w1").set({
      ownerUid: ALICE_UID,
      photoDataUri: "https://example.com/not-inline.png",
      updatedAt: pastDate(1000),
    })
  );

  // Valid upload & replace succeed
  await assertSucceeds(
    aliceDb.collection("worker_photos").doc("w1").set({
      ownerUid: ALICE_UID,
      photoDataUri: validUri,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(bobDb.collection("worker_photos").doc("w1").get());
  await assertFails(bobDb.collection("worker_photos").get());
});

test("Reviews: 1 per user per worker, no self-review, only on approved workers", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("workers").doc("w_approved").set(makeWorkerPayload({ status: "approved" }));
    await ctx.firestore().collection("workers").doc("w_pending").set(makeWorkerPayload({ status: "pending" }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  // Self-review denied
  await assertFails(
    aliceDb.collection("reviews").doc(`w_approved_${ALICE_UID}`).set({
      workerId: "w_approved",
      workerOwnerUid: ALICE_UID,
      reviewerUid: ALICE_UID,
      reviewerName: "Karim",
      rating: 5,
      comment: "I am the best!",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Review on pending worker denied
  await assertFails(
    bobDb.collection("reviews").doc(`w_pending_${BOB_UID}`).set({
      workerId: "w_pending",
      workerOwnerUid: ALICE_UID,
      reviewerUid: BOB_UID,
      reviewerName: "Bob",
      rating: 4,
      comment: "Good",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Wrong doc ID (trying to bypass 1-review-per-user) denied
  await assertFails(
    bobDb.collection("reviews").doc("arbitrary_id").set({
      workerId: "w_approved",
      workerOwnerUid: ALICE_UID,
      reviewerUid: BOB_UID,
      reviewerName: "Bob",
      rating: 5,
      comment: "Trying duplicate",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid review succeeds
  await assertSucceeds(
    bobDb.collection("reviews").doc(`w_approved_${BOB_UID}`).set({
      workerId: "w_approved",
      workerOwnerUid: ALICE_UID,
      reviewerUid: BOB_UID,
      reviewerName: "Bob",
      rating: 5,
      comment: "Very polite and fixed quickly!",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned list query succeeds
  await assertSucceeds(
    bobDb.collection("reviews")
      .where("workerId", "==", "w_approved")
      .where("visibility", "==", "public")
      .get()
  );

  // Alice cannot edit Bob's review
  await assertFails(
    aliceDb.collection("reviews").doc(`w_approved_${BOB_UID}`).update({
      rating: 5,
      comment: "Edited by worker",
      updatedAt: pastDate(500),
    })
  );
});

test("Reports: reporter can create and read own; others cannot read; admin can read", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("workers").doc("w1").set(makeWorkerPayload({ status: "approved" }));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      workerId: "w1",
      reporterUid: BOB_UID,
      reason: "overcharge",
      details: "Asked double the listed rate.",
      createdAt: pastDate(1000),
    })
  );

  await assertFails(aliceDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(bobDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(adminDb.collection("reports").doc("rep_1").get());
});

test("Users collection: strictly owner isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Karim",
      language: "bn",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      updatedAt: pastDate(500),
    })
  );
});

test("App feedback: user can submit bug/feature with status open; cross-user read denied; admin manages", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = pastDate(1500);

  // Unauthenticated denied
  await assertFails(
    unauth.collection("app_feedback").doc("fb_0").set({
      reporterUid: ALICE_UID,
      type: "bug",
      message: "Unauthenticated bug report",
      deviceInfo: "Android 15",
      status: "open",
      createdAt: now,
    })
  );

  // Invalid type rejected
  await assertFails(
    bobDb.collection("app_feedback").doc("fb_bad_type").set({
      reporterUid: BOB_UID,
      type: "spam",
      message: "Invalid feedback type test",
      deviceInfo: "Android 15",
      status: "open",
      createdAt: now,
    })
  );

  // Too-short message rejected
  await assertFails(
    bobDb.collection("app_feedback").doc("fb_short").set({
      reporterUid: BOB_UID,
      type: "bug",
      message: "hi",
      deviceInfo: "Android 15",
      status: "open",
      createdAt: now,
    })
  );

  // Cannot spoof status as resolved on create
  await assertFails(
    bobDb.collection("app_feedback").doc("fb_status").set({
      reporterUid: BOB_UID,
      type: "feature",
      message: "Please add dark mode toggle",
      deviceInfo: "Android 15",
      status: "resolved",
      createdAt: now,
    })
  );

  // Valid bug report & feature suggestion succeed
  await assertSucceeds(
    bobDb.collection("app_feedback").doc("fb_1").set({
      reporterUid: BOB_UID,
      type: "bug",
      message: "Search bar feels slow on older phone.",
      deviceInfo: "Android 11 (API 30) • Redmi Note 9",
      status: "open",
      createdAt: now,
    })
  );

  // Other user cannot read Bob's feedback
  await assertFails(aliceDb.collection("app_feedback").doc("fb_1").get());

  // Bob can read own feedback
  await assertSucceeds(bobDb.collection("app_feedback").doc("fb_1").get());

  // Bob cannot update own feedback status
  await assertFails(
    bobDb.collection("app_feedback").doc("fb_1").update({ status: "resolved" })
  );

  // Admin can read, list, and update status
  await assertSucceeds(adminDb.collection("app_feedback").doc("fb_1").get());
  await assertSucceeds(adminDb.collection("app_feedback").get());
  await assertSucceeds(
    adminDb.collection("app_feedback").doc("fb_1").update({ status: "resolved" })
  );
});

test("Notifications: strict sender auth, recipient isolation, and read-only update by recipient", async () => {
  const now = pastDate(1500);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("workers").doc("w1").set(makeWorkerPayload({ status: "approved" }));
    await ctx.firestore().collection("reviews").doc(`w1_${BOB_UID}`).set({
      workerId: "w1",
      workerOwnerUid: ALICE_UID,
      reviewerUid: BOB_UID,
      reviewerName: "Bob",
      rating: 5,
      comment: "Great service!",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const validReviewNotif = {
    recipientUid: ALICE_UID,
    senderUid: BOB_UID,
    type: "new_review",
    titleBn: "নতুন রিভিউ",
    titleEn: "New review",
    bodyBn: "আপনি ৫ স্টার রিভিউ পেয়েছেন।",
    bodyEn: "You received a 5-star review.",
    refId: "w1",
    read: false,
    createdAt: now,
  };

  // Bob cannot spoof admin approval notification
  await assertFails(
    bobDb.collection("notifications").doc("n_spoof").set({
      ...validReviewNotif,
      type: "worker_approved",
    })
  );

  // Valid new_review notification from actual reviewer succeeds
  await assertSucceeds(
    bobDb.collection("notifications").doc("n_rev").set(validReviewNotif)
  );

  // Admin can send worker_approved notification
  await assertSucceeds(
    adminDb.collection("notifications").doc("n_adm").set({
      recipientUid: ALICE_UID,
      senderUid: ADMIN_UID,
      type: "worker_approved",
      titleBn: "প্রোফাইল অনুমোদিত",
      titleEn: "Profile approved",
      bodyBn: "আপনার প্রোফাইল এখন লাইভ!",
      bodyEn: "Your profile is now live!",
      refId: "w1",
      read: false,
      createdAt: now,
    })
  );

  // Bob cannot read Alice's notification
  await assertFails(bobDb.collection("notifications").doc("n_adm").get());

  // Alice can read & mark own notification read, but cannot alter body
  await assertSucceeds(aliceDb.collection("notifications").doc("n_adm").get());
  await assertSucceeds(
    aliceDb.collection("notifications").doc("n_adm").update({ read: true })
  );
  await assertFails(
    aliceDb.collection("notifications").doc("n_adm").update({ titleEn: "Hacked" })
  );
});




