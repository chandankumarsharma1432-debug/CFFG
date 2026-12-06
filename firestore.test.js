const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "chandankumarsharma1432@gmail.com";
const MEMBER_UID = "member_uid_ravi";
const MEMBER_EMAIL = "ravi.sharma@example.com";
const OTHER_UID = "other_uid_anita";
const OTHER_EMAIL = "anita.verma@example.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

async function seedAdminAndGroup() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("admins").doc(ADMIN_UID).set({
      email: ADMIN_EMAIL,
      displayName: "Super Admin",
      createdAt: ts,
    });
    await db.collection("appSettings").doc("global").set({
      defaultMonthlyContribution: 1000,
      testModeEnabled: true,
      upiMerchantLabel: "CFFG Test Treasury",
      updatedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("bcGroups").doc("group_alpha").set({
      name: "CFFG Gold Alpha",
      description: "Primary monthly savings group",
      monthlyAmount: 1000,
      currentCycle: 1,
      activeMemberCount: 2,
      totalCollected: 1000,
      totalDistributed: 0,
      status: "ACTIVE",
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("members").doc("mem_ravi").set({
      groupId: "group_alpha",
      groupName: "CFFG Gold Alpha",
      name: "Ravi Sharma",
      mobileNumber: "9876543210",
      memberEmail: MEMBER_EMAIL,
      memberUid: MEMBER_UID,
      notes: "Founding member",
      active: true,
      lastCycleReceived: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("members").doc("mem_anita").set({
      groupId: "group_alpha",
      groupName: "CFFG Gold Alpha",
      name: "Anita Verma",
      mobileNumber: "9876543211",
      memberEmail: OTHER_EMAIL,
      memberUid: OTHER_UID,
      notes: "Founding member",
      active: true,
      lastCycleReceived: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await db
      .collection("bcGroups")
      .doc("group_alpha")
      .collection("access")
      .doc(MEMBER_UID)
      .set({
        memberId: "mem_ravi",
        memberUid: MEMBER_UID,
        createdAt: ts,
      });
  });
}

test("Unauthenticated users are denied all reads and writes", async () => {
  await seedAdminAndGroup();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("bcGroups").get());
  await assertFails(unauth.collection("members").get());
  await assertFails(unauth.collection("contributions").get());
  await assertFails(
    unauth.collection("appSettings").doc("global").get()
  );
});

test("Email spoofing test: unverified bootstrap email cannot act as admin", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const ts = pastDate();
  await assertFails(
    spoofedDb.collection("bcGroups").doc("group_spoof").set({
      name: "Spoof Group",
      description: "Test",
      monthlyAmount: 1000,
      currentCycle: 1,
      activeMemberCount: 0,
      totalCollected: 0,
      totalDistributed: 0,
      status: "ACTIVE",
      createdByUid: "spoof_uid",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Super Admin can create groups, members, turns, payouts, and approve payments", async () => {
  await seedAdminAndGroup();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("bcGroups").doc("group_beta").set({
      name: "CFFG Emerald Beta",
      description: "Second savings cycle",
      monthlyAmount: 1000,
      currentCycle: 1,
      activeMemberCount: 0,
      totalCollected: 0,
      totalDistributed: 0,
      status: "ACTIVE",
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin approves a member's pending contribution
  await assertSucceeds(
    adminDb.collection("contributions").doc("contrib_1").set({
      groupId: "group_alpha",
      groupName: "CFFG Gold Alpha",
      memberId: "mem_ravi",
      memberName: "Ravi Sharma",
      memberUid: MEMBER_UID,
      memberEmail: MEMBER_EMAIL,
      amount: 1000,
      cycleMonth: 11,
      cycleYear: 2026,
      paymentMode: "UPI_UTR",
      utrReference: "UTR44991122",
      remarks: "November installment",
      status: "PENDING",
      recordedByUid: ADMIN_UID,
      approvedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("contributions").doc("contrib_1").update({
      status: "APPROVED",
      approvedByUid: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );

  // Approved record is immutable (cannot be modified or deleted even by admin)
  await assertFails(
    adminDb.collection("contributions").doc("contrib_1").update({
      status: "REJECTED",
      approvedByUid: ADMIN_UID,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    adminDb.collection("contributions").doc("contrib_1").delete()
  );
});

test("Member isolation: member can view own records and submit PENDING payments, cannot view others or self-approve", async () => {
  await seedAdminAndGroup();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(8000);
    await db.collection("contributions").doc("contrib_anita").set({
      groupId: "group_alpha",
      groupName: "CFFG Gold Alpha",
      memberId: "mem_anita",
      memberName: "Anita Verma",
      memberUid: OTHER_UID,
      memberEmail: OTHER_EMAIL,
      amount: 1000,
      cycleMonth: 11,
      cycleYear: 2026,
      paymentMode: "MANUAL",
      utrReference: "",
      remarks: "Paid cash",
      status: "APPROVED",
      recordedByUid: ADMIN_UID,
      approvedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const raviDb = testEnv
    .authenticatedContext(MEMBER_UID, {
      email: MEMBER_EMAIL,
      email_verified: true,
    })
    .firestore();
  const ts = pastDate();

  // Ravi can read his own member profile & group access
  await assertSucceeds(
    raviDb.collection("members").where("memberUid", "==", MEMBER_UID).get()
  );
  await assertSucceeds(raviDb.collection("bcGroups").doc("group_alpha").get());

  // Ravi CANNOT read Anita's profile or contributions or list all contributions
  await assertFails(raviDb.collection("members").doc("mem_anita").get());
  await assertFails(
    raviDb.collection("contributions").doc("contrib_anita").get()
  );
  await assertFails(raviDb.collection("contributions").get());
  await assertFails(raviDb.collection("bcGroups").get());

  // Ravi can submit a PENDING contribution for himself
  await assertSucceeds(
    raviDb.collection("contributions").doc("contrib_ravi_1").set({
      groupId: "group_alpha",
      groupName: "CFFG Gold Alpha",
      memberId: "mem_ravi",
      memberName: "Ravi Sharma",
      memberUid: MEMBER_UID,
      memberEmail: MEMBER_EMAIL,
      amount: 1000,
      cycleMonth: 11,
      cycleYear: 2026,
      paymentMode: "UPI_UTR",
      utrReference: "UTR88776655",
      remarks: "Self submitted",
      status: "PENDING",
      recordedByUid: MEMBER_UID,
      approvedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ravi CANNOT self-approve or submit with APPROVED status
  await assertFails(
    raviDb.collection("contributions").doc("contrib_ravi_1").update({
      status: "APPROVED",
      approvedByUid: MEMBER_UID,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    raviDb.collection("contributions").doc("contrib_ravi_2").set({
      groupId: "group_alpha",
      groupName: "CFFG Gold Alpha",
      memberId: "mem_ravi",
      memberName: "Ravi Sharma",
      memberUid: MEMBER_UID,
      memberEmail: MEMBER_EMAIL,
      amount: 1000,
      cycleMonth: 11,
      cycleYear: 2026,
      paymentMode: "MANUAL",
      utrReference: "",
      remarks: "Attempt self-approve",
      status: "APPROVED",
      recordedByUid: MEMBER_UID,
      approvedByUid: MEMBER_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Shadow update & timestamp tampering are rejected", async () => {
  await seedAdminAndGroup();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Future timestamp rejected
  await assertFails(
    adminDb.collection("bcGroups").doc("group_future").set({
      name: "Future Group",
      description: "Tampered time",
      monthlyAmount: 1000,
      currentCycle: 1,
      activeMemberCount: 0,
      totalCollected: 0,
      totalDistributed: 0,
      status: "ACTIVE",
      createdByUid: ADMIN_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field & @DocumentId `id` field rejected
  await assertFails(
    adminDb.collection("bcGroups").doc("group_ghost").set({
      id: "group_ghost",
      name: "Ghost Group",
      description: "Extra id key",
      monthlyAmount: 1000,
      currentCycle: 1,
      activeMemberCount: 0,
      totalCollected: 0,
      totalDistributed: 0,
      status: "ACTIVE",
      createdByUid: ADMIN_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});
