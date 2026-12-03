const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const OWNER_UID = "owner_uid_admin";
const OWNER_EMAIL = "sheharamadhanshehafadhil@gmail.com";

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

function buildUserDoc(uid, now) {
  return {
    uid,
    email: `${uid}@gmail.com`,
    displayName: "Nuvia User",
    planId: "free",
    planName: "Free Explorer",
    isPremium: false,
    isVideoSubscribed: false,
    subscriptionStatus: "NONE",
    subscriptionPrice: "0",
    subscriptionExpiryDate: 0,
    subscriptionRenewalDate: 0,
    videoGenerationEnabled: false,
    createdAt: now,
    updatedAt: now,
  };
}

function buildGenerationJobDoc(uid, now, overrides = {}) {
  return {
    userId: uid,
    mediaType: "image",
    operationType: "generate",
    prompt: "Serengeti sunset in golden studio lighting",
    aspectRatio: "16:9",
    resolution: "2K",
    providerId: "firebase_ai",
    modelName: "gemini-nano-banana-2.1",
    status: "COMPLETED",
    localUri: "file:///data/user/0/app/files/generated_images/img_1.png",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildProviderConfigDoc(now, uid) {
  return {
    chatProviderId: "firebase_ai",
    chatModelName: "gemini-3.8-flash",
    geminiBackendMode: "auto_failover",
    paidBillingProjectActive: false,
    fallbackChatProviderId: "firebase_vertex_ai",
    fallbackChatModelName: "gemini-3.5-flash-lite",
    chatGatewayBaseUrl: "",
    imageProviderId: "firebase_ai",
    imageModelName: "gemini-nano-banana-2.1",
    imageEditingProviderId: "firebase_ai",
    imageEditingModelName: "gemini-nano-banana-2.1",
    videoProviderId: "google_veo",
    videoModelName: "veo-2.0-generate-001",
    videoGatewayBaseUrl: "https://video-gateway.example.com",
    imageGatewayBaseUrl: "",
    dailyVideoLimit: 6,
    videoCost10sTSh: 800,
    videoCost15sTSh: 1200,
    updatedByUid: uid,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write users, generation_jobs, or admin_config", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(buildUserDoc(ALICE_UID, past)));
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("generation_jobs").doc("job_1").set(
      buildGenerationJobDoc(ALICE_UID, past)
    )
  );
  await assertFails(unauth.collection("admin_config").doc("generation_providers").get());
});

test("Authenticated owner can create & update their own user profile and generation jobs, while extra id field and immutable edits fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(buildUserDoc(ALICE_UID, created)));

  // Partial update mirroring SubscriptionManagementService
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      planId: "monthly",
      planName: "Monthly Pro",
      isPremium: true,
      isVideoSubscribed: true,
      subscriptionStatus: "ACTIVE",
      videoGenerationEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt or adding unexpected isAdmin field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid generation job without @DocumentId `id` field succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("generation_jobs").doc("job_1").set(
      buildGenerationJobDoc(ALICE_UID, created)
    )
  );

  // Including `id` or tampered future timestamp or invalid mediaType fails
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("generation_jobs").doc("job_bad_id").set({
      id: "job_bad_id",
      ...buildGenerationJobDoc(ALICE_UID, created),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("generation_jobs").doc("job_bad_ts").set(
      buildGenerationJobDoc(ALICE_UID, new Date(Date.now() + 60000))
    )
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("generation_jobs").doc("job_bad_type").set(
      buildGenerationJobDoc(ALICE_UID, created, { mediaType: "audio" })
    )
  );

  // Replicate exact Kotlin repository query: orderBy("createdAt", "desc").limit(50)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("generation_jobs")
      .orderBy("createdAt", "desc")
      .limit(50)
      .get()
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's profile or generation jobs", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(buildUserDoc(BOB_UID, past));
    await adminDb.collection("users").doc(BOB_UID).collection("generation_jobs").doc("bob_job").set(
      buildGenerationJobDoc(BOB_UID, past)
    );
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).get());
  await assertFails(alice.collection("users").doc(BOB_UID).update({ displayName: "Hijack", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(alice.collection("users").get()); // No user enumeration
  await assertFails(alice.collection("users").doc(BOB_UID).collection("generation_jobs").get());
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("generation_jobs").doc("new_job").set(
      buildGenerationJobDoc(BOB_UID, past)
    )
  );
});

test("Admin config: signed-in users can read, only verified owner/admin can write, privilege escalation blocked", async () => {
  const now = new Date(Date.now() - 5000);
  const regularUser = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const ownerUser = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // Regular user cannot write admin_config or admins collection
  await assertFails(
    regularUser.collection("admin_config").doc("generation_providers").set(
      buildProviderConfigDoc(now, ALICE_UID)
    )
  );
  await assertFails(
    regularUser.collection("admins").doc(ALICE_UID).set({ role: "admin" })
  );

  // Verified owner can create and update admin_config/generation_providers
  await assertSucceeds(
    ownerUser.collection("admin_config").doc("generation_providers").set(
      buildProviderConfigDoc(now, OWNER_UID)
    )
  );
  await assertSucceeds(
    ownerUser.collection("admin_config").doc("generation_providers").update({
      imageModelName: "gemini-3-pro-image",
      geminiBackendMode: "vertex_ai_paid",
      paidBillingProjectActive: true,
      fallbackChatProviderId: "cloud_gateway",
      fallbackChatModelName: "gemini-3.5-flash-lite",
      chatGatewayBaseUrl: "https://chat-proxy.example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid type for paidBillingProjectActive is rejected
  await assertFails(
    ownerUser.collection("admin_config").doc("generation_providers").update({
      paidBillingProjectActive: "yes",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Signed-in regular user can read runtime provider config
  await assertSucceeds(regularUser.collection("admin_config").doc("generation_providers").get());
  // Unfiltered list on admin_config rejected for non-admin
  await assertFails(regularUser.collection("admin_config").get());
});
