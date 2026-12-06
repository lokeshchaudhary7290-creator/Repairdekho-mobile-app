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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = () => new Date(Date.now() - 1000);
const futureTs = () => new Date(Date.now() + 60000);

function validUserProfile(uid) {
  return {
    userId: uid,
    displayName: "Alice Sharma",
    email: "alice@example.com",
    phone: "+91 98765 43210",
    address: "Flat 402, Sector 100, Noida",
    city: "Delhi NCR",
    pincode: "201301",
    isOnboarded: true,
    savedCartItemIds: ["acc_glass"],
    createdAt: pastTs(),
    updatedAt: pastTs(),
  };
}

function validBooking(uid) {
  return {
    userId: uid,
    customerName: "Alice Sharma",
    customerPhone: "+91 98765 43210",
    alternatePhone: "",
    address: "Flat 402, Sector 100, Noida",
    landmark: "Near Metro Gate 2",
    city: "Delhi NCR",
    deviceModelName: "iPhone 15 Pro",
    brandName: "Apple",
    issuesSummary: "Broken Screen / Display",
    issuesDetails: "Crack near top bezel",
    customerNote: "Call on arrival",
    scheduledDate: "Tomorrow, 16 Nov",
    timeSlot: "2 PM - 4 PM",
    status: "Scheduled",
    isInspectionOnly: false,
    totalAmount: 3299,
    technicianName: "Awaiting Assignment",
    technicianPhone: "",
    callCount: 0,
    lastContactNote: "",
    rating: 0,
    cancellationReason: "",
    createdAt: pastTs(),
    updatedAt: pastTs(),
  };
}

function validReview(uid) {
  return {
    userId: uid,
    customerName: "Alice Sharma",
    location: "Sector 100, Noida",
    deviceModelId: "m_ip15p",
    deviceModelName: "iPhone 15 Pro",
    brandId: "apple",
    serviceId: "issue_screen",
    serviceTitle: "OLED Display Replacement",
    rating: 5,
    reviewText: "Engineer fixed my screen in 25 mins right at home.",
    dateText: "Just now",
    isVerifiedDoorstep: true,
    turnaroundMinutes: 25,
    helpfulCount: 1,
    createdAt: pastTs(),
    updatedAt: pastTs(),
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

// --- 1. UNAUTHENTICATED REJECTIONS ---

test("Unauthenticated caller cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("bookings").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("catalog_models").where("isActive", "==", true).get());
  await assertFails(unauthDb.collection("reviews").where("isVerifiedDoorstep", "==", true).get());
  await assertFails(unauthDb.collection("bookings").doc("RD-10001").set(validBooking(ALICE_UID)));
});

// --- 2. USERS PROFILE & PII ISOLATION ---

test("Owner can create, read, and update own user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "+91 98111 22334",
      savedCartItemIds: ["acc_glass", "acc_charger"],
      updatedAt: pastTs(),
    })
  );
});

test("Cross-user PII blanket test: Bob cannot read or overwrite Alice profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID));
  });
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).set(validUserProfile(BOB_UID))
  );
});

test("Shadow update test: Ghost field rejected on user profile and booking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserProfile(ALICE_UID),
      isAdmin: true,
    })
  );
  await assertFails(
    aliceDb.collection("bookings").doc("RD-10002").set({
      ...validBooking(ALICE_UID),
      shadowBypass: true,
    })
  );
});

// --- 3. BOOKINGS OWNERSHIP, QUERIES & STATE LOCKS ---

test("Authenticated customer can create own booking and query own bookings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-10003").set(validBooking(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("bookings").where("userId", "==", ALICE_UID).get()
  );
  // Rules are not filters: unfiltered query must fail
  await assertFails(aliceDb.collection("bookings").get());
});

test("Identity spoofing & invalid status rejected on booking creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("bookings").doc("RD-10004").set(validBooking(BOB_UID))
  );
  await assertFails(
    aliceDb.collection("bookings").doc("RD-10005").set({
      ...validBooking(ALICE_UID),
      status: "Completed",
    })
  );
  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("bookings").doc("RD-10006").set({
      ...validBooking(ALICE_UID),
      createdAt: futureTs(),
    })
  );
});

test("Cross-user booking read/update fails and owner cannot hijack technician assignment or price", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-10007").set(validBooking(ALICE_UID))
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("bookings").doc("RD-10007").get());
  await assertFails(
    bobDb.collection("bookings").doc("RD-10007").update({
      status: "Cancelled",
      cancellationReason: "Hacked",
      updatedAt: pastTs(),
    })
  );

  // Alice cannot set price to 0 or mark Completed herself
  await assertFails(
    aliceDb.collection("bookings").doc("RD-10007").update({
      totalAmount: 0,
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    aliceDb.collection("bookings").doc("RD-10007").update({
      status: "Completed",
      updatedAt: pastTs(),
    })
  );

  // Alice CAN reschedule or cancel
  await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-10007").update({
      scheduledDate: "Next Day",
      timeSlot: "4 PM - 6 PM",
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-10007").update({
      status: "Cancelled",
      cancellationReason: "Need to travel",
      updatedAt: pastTs(),
    })
  );

  // Terminal state locked for non-admin once Cancelled
  await assertFails(
    aliceDb.collection("bookings").doc("RD-10007").update({
      scheduledDate: "Reschedule after cancel",
      timeSlot: "10 AM - 12 PM",
      updatedAt: pastTs(),
    })
  );
});

test("Owner can rate completed booking but cannot alter price afterward", async () => {
  const ts = pastTs();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("bookings").doc("RD-10008").set({
      ...validBooking(ALICE_UID),
      status: "Completed",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-10008").update({
      rating: 5,
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    aliceDb.collection("bookings").doc("RD-10008").update({
      rating: 5,
      totalAmount: 1,
      updatedAt: pastTs(),
    })
  );
});

// --- 4. EMAIL SPOOFING & ADMIN OVERRIDE TESTS ---

test("Email spoofing test: unverified admin email is rejected; verified admin email succeeds", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("bookings").doc("RD-10009").set(validBooking(ALICE_UID));
  });

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "NishantJaat58@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(spoofedAdminDb.collection("bookings").get());
  await assertFails(
    spoofedAdminDb.collection("catalog_models").doc("m_new").set({
      brandId: "apple",
      name: "iPhone 16 Pro",
      modelNumber: "A3293",
      deviceType: "PHONE",
      startingPrice: 4999,
      isActive: true,
      lastUpdated: 1000,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(verifiedAdminDb.collection("bookings").get());
  await assertSucceeds(
    verifiedAdminDb.collection("bookings").doc("RD-10009").update({
      status: "Technician Assigned",
      technicianName: "Vikram Malhotra",
      technicianPhone: "+91 98112 34567",
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    verifiedAdminDb.collection("catalog_models").doc("m_new").set({
      brandId: "apple",
      name: "iPhone 16 Pro",
      modelNumber: "A3293",
      deviceType: "PHONE",
      startingPrice: 4999,
      isActive: true,
      lastUpdated: 1000,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});

// --- 5. REVIEWS & CATALOG ISOLATION ---

test("Signed-in users can read active catalog and post reviews but cannot tamper with review text", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("reviews").doc("rev_101").set(validReview(ALICE_UID)));
  await assertSucceeds(
    bobDb.collection("reviews").where("isVerifiedDoorstep", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("reviews").doc("rev_101").update({
      helpfulCount: 2,
      updatedAt: pastTs(),
    })
  );
  // Bob cannot rewrite Alice's review text or jump helpfulCount by 100
  await assertFails(
    bobDb.collection("reviews").doc("rev_101").update({
      reviewText: "Tampered",
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    bobDb.collection("reviews").doc("rev_101").update({
      helpfulCount: 102,
      updatedAt: pastTs(),
    })
  );

  // Regular user cannot write catalog collections or admins collection
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({ uid: ALICE_UID, createdAt: pastTs() })
  );
  await assertFails(
    aliceDb.collection("serviceable_areas").doc("999999").set({
      pincode: "999999",
      areaName: "Fake",
      city: "Nowhere",
      isActive: true,
      minOrderValue: 0,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("serviceable_areas").where("isActive", "==", true).get()
  );
  await assertSucceeds(
    aliceDb.collection("discount_codes").where("isActive", "==", true).get()
  );
});

// --- 6. TECHNICIAN RBAC & FIELD JOB UPDATES ---

function validTechnicianDoc(uid, name = "Vikram Malhotra", isActive = true) {
  return {
    uid,
    techId: "t_1",
    name,
    phone: "+91 98112 34567",
    email: "tech@repairdekho.in",
    specialty: "Apple & Flagship Specialist",
    rating: 4.9,
    completedJobs: 342,
    isActive,
    createdAt: pastTs(),
    updatedAt: pastTs(),
  };
}

test("Technician RBAC: only admin manages /technicians, active tech updates assigned job only and cannot alter price", async () => {
  const TECH_UID = "tech_vikram_1";
  const OTHER_TECH_UID = "tech_rahul_2";

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const otherTechDb = testEnv.authenticatedContext(OTHER_TECH_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();

  // Customer cannot self-register as technician
  await assertFails(
    aliceDb.collection("technicians").doc(ALICE_UID).set(validTechnicianDoc(ALICE_UID, "Fake Tech"))
  );

  // Admin creates technician allowlist docs
  await assertSucceeds(
    adminDb.collection("technicians").doc(TECH_UID).set(validTechnicianDoc(TECH_UID, "Vikram Malhotra", true))
  );
  await assertSucceeds(
    adminDb.collection("technicians").doc(OTHER_TECH_UID).set(validTechnicianDoc(OTHER_TECH_UID, "Rahul Sharma", true))
  );

  // Customer creates booking and admin assigns Vikram
  await assertSucceeds(aliceDb.collection("bookings").doc("RD-20001").set(validBooking(ALICE_UID)));
  await assertSucceeds(
    adminDb.collection("bookings").doc("RD-20001").update({
      status: "Technician Assigned",
      technicianName: "Vikram Malhotra",
      technicianPhone: "+91 98112 34567",
      technicianUid: TECH_UID,
      updatedAt: pastTs(),
    })
  );

  // Other technician Rahul cannot read or update Vikram's assigned job
  await assertFails(otherTechDb.collection("bookings").doc("RD-20001").get());
  await assertFails(
    otherTechDb.collection("bookings").doc("RD-20001").update({
      status: "Out for Doorstep Visit",
      updatedAt: pastTs(),
    })
  );

  // Assigned technician Vikram CAN read & progress status, notes, proof photos, payment collection
  await assertSucceeds(techDb.collection("bookings").doc("RD-20001").get());
  await assertSucceeds(
    techDb.collection("bookings").where("technicianUid", "==", TECH_UID).get()
  );
  await assertSucceeds(
    techDb.collection("bookings").doc("RD-20001").update({
      status: "Out for Doorstep Visit",
      technicianNotes: "On the way to Noida Sector 100",
      paymentCollectionStatus: "Pending",
      updatedAt: pastTs(),
    })
  );

  // Vikram CANNOT tamper with totalAmount or completionOtp
  await assertFails(
    techDb.collection("bookings").doc("RD-20001").update({
      totalAmount: 99999,
      updatedAt: pastTs(),
    })
  );

  // Vikram completes job -> terminal lock blocks subsequent technician edits
  await assertSucceeds(
    techDb.collection("bookings").doc("RD-20001").update({
      status: "Completed & Tested",
      technicianNotes: "OLED calibrated & water seal restored",
      proofPhotoUris: "content://media/picker/101",
      paymentCollectionStatus: "UPI Collected",
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    techDb.collection("bookings").doc("RD-20001").update({
      paymentCollectionStatus: "Pending",
      updatedAt: pastTs(),
    })
  );
});

test("Booking selectedAccessories persists cleanly, enforces validation, and is readable by assigned technician", async () => {
  const TECH_UID = "tech_vikram_acc";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("technicians").doc(TECH_UID).set(validTechnicianDoc(TECH_UID, "Vikram Malhotra", true))
  );

  // Oversized or invalid selectedAccessories must be rejected
  await assertFails(
    aliceDb.collection("bookings").doc("RD-20002").set({
      ...validBooking(ALICE_UID),
      selectedAccessories: "NotAList",
    })
  );

  // Valid booking with selectedAccessories & customerNote succeeds
  await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-20003").set({
      ...validBooking(ALICE_UID),
      selectedAccessories: ["9D Tempered Glass", "25W Fast Charger"],
      customerNote: "Bring 25W adapter and call before arriving",
    })
  );

  await assertSucceeds(
    adminDb.collection("bookings").doc("RD-20003").update({
      status: "Technician Assigned",
      technicianName: "Vikram Malhotra",
      technicianPhone: "+91 98112 34567",
      technicianUid: TECH_UID,
      updatedAt: pastTs(),
    })
  );

  const techDoc = await assertSucceeds(techDb.collection("bookings").doc("RD-20003").get());
  const data = techDoc.data();
  if (!Array.isArray(data.selectedAccessories) || data.selectedAccessories.length !== 2) {
    throw new Error(`Expected 2 selectedAccessories in Firestore doc, got ${JSON.stringify(data.selectedAccessories)}`);
  }
});

test("Catalog brands and per-model device service overrides enforce admin-only writes and signed-in active reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();

  const brandDoc = {
    name: "Nothing",
    shortCode: "NTG",
    brandColorHex: 0xFF111827,
    textColorHex: 0xFFFFFFFF,
    sortOrder: 8,
    isActive: true,
    lastUpdated: 1700000000000,
    createdAt: pastTs(),
    updatedAt: pastTs(),
  };

  // Non-admin cannot create or update brands
  await assertFails(aliceDb.collection("catalog_brands").doc("nothing").set(brandDoc));

  // Admin creates and updates brand, signed-in customer can list active brands
  await assertSucceeds(adminDb.collection("catalog_brands").doc("nothing").set(brandDoc));
  await assertSucceeds(
    adminDb.collection("catalog_brands").doc("nothing").update({
      sortOrder: 9,
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(aliceDb.collection("catalog_brands").where("isActive", "==", true).get());

  const dsDoc = {
    deviceModelId: "model_ip15pm",
    serviceId: "service_screen_oled",
    serviceTitle: "OLED Screen Replacement",
    serviceSubtitle: "Genuine calibrated display panel",
    tagText: "Most Popular",
    warrantyText: "6 Months Warranty",
    cost: 4999,
    turnaroundMinutes: 45,
    iconKey: "screen",
    isActive: true,
    lastUpdated: 1700000000000,
    createdAt: pastTs(),
    updatedAt: pastTs(),
  };

  // Non-admin cannot create or delete device service overrides
  await assertFails(
    aliceDb.collection("catalog_device_services").doc("ds_model_ip15pm_service_screen_oled").set(dsDoc)
  );

  // Admin creates, updates, and signed-in customer reads active device services
  await assertSucceeds(
    adminDb.collection("catalog_device_services").doc("ds_model_ip15pm_service_screen_oled").set(dsDoc)
  );
  await assertSucceeds(
    adminDb.collection("catalog_device_services").doc("ds_model_ip15pm_service_screen_oled").update({
      cost: 5499,
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("catalog_device_services").where("isActive", "==", true).get()
  );

  // Admin can delete both
  await assertSucceeds(
    adminDb.collection("catalog_device_services").doc("ds_model_ip15pm_service_screen_oled").delete()
  );
  await assertSucceeds(adminDb.collection("catalog_brands").doc("nothing").delete());
});

// --- 7. ORDER STATUS HISTORY SUBCOLLECTION SECURITY TESTS ---

function validStatusHistory(orderId, userId, overrides = {}) {
  return {
    orderId,
    userId,
    technicianUid: "",
    technicianName: "Awaiting Assignment",
    previousStatus: "",
    newStatus: "Requested",
    statusNote: "Order booked by customer",
    updatedBy: "Customer",
    changedAtMillis: 1750000000000,
    createdAt: pastTs(),
    updatedAt: pastTs(),
    ...overrides,
  };
}

test("Order status_history subcollection enforces owner/assigned-tech/admin access and prevents customer stage forgery", async () => {
  const TECH_UID = "tech_vikram_hist";
  const OTHER_TECH_UID = "tech_rahul_hist";
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const otherTechDb = testEnv.authenticatedContext(OTHER_TECH_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("technicians").doc(TECH_UID).set(validTechnicianDoc(TECH_UID, "Vikram Malhotra", true))
  );
  await assertSucceeds(
    adminDb.collection("technicians").doc(OTHER_TECH_UID).set(validTechnicianDoc(OTHER_TECH_UID, "Rahul Sharma", true))
  );

  // Alice creates booking + initial 'Requested' history entry
  await assertSucceeds(aliceDb.collection("bookings").doc("RD-30001").set(validBooking(ALICE_UID)));
  await assertSucceeds(
    aliceDb
      .collection("bookings")
      .doc("RD-30001")
      .collection("status_history")
      .doc("sh_1_requested")
      .set(validStatusHistory("RD-30001", ALICE_UID))
  );

  // Customer Alice CANNOT forge 'In Progress', 'Repaired', or 'Delivered' history entries
  await assertFails(
    aliceDb
      .collection("bookings")
      .doc("RD-30001")
      .collection("status_history")
      .doc("sh_forged")
      .set(
        validStatusHistory("RD-30001", ALICE_UID, {
          previousStatus: "Requested",
          newStatus: "Delivered",
          updatedBy: "Alice",
        })
      )
  );

  // Unauthenticated caller & other user Bob cannot read/list history
  await assertFails(
    unauthDb.collection("bookings").doc("RD-30001").collection("status_history").get()
  );
  await assertFails(
    bobDb.collection("bookings").doc("RD-30001").collection("status_history").get()
  );
  await assertFails(
    bobDb
      .collection("bookings")
      .doc("RD-30001")
      .collection("status_history")
      .doc("sh_1_requested")
      .get()
  );

  // Admin assigns Vikram to RD-30001
  await assertSucceeds(
    adminDb.collection("bookings").doc("RD-30001").update({
      status: "Technician Assigned",
      technicianName: "Vikram Malhotra",
      technicianPhone: "+91 98112 34567",
      technicianUid: TECH_UID,
      updatedAt: pastTs(),
    })
  );

  // Unassigned technician Rahul cannot read or append to RD-30001 status_history
  await assertFails(
    otherTechDb.collection("bookings").doc("RD-30001").collection("status_history").get()
  );
  await assertFails(
    otherTechDb
      .collection("bookings")
      .doc("RD-30001")
      .collection("status_history")
      .doc("sh_other_tech")
      .set(
        validStatusHistory("RD-30001", ALICE_UID, {
          technicianUid: OTHER_TECH_UID,
          technicianName: "Rahul Sharma",
          previousStatus: "Requested",
          newStatus: "In Progress",
          updatedBy: "Rahul",
        })
      )
  );

  // Assigned technician Vikram CAN list existing history and append 'In Progress' & 'Delivered'
  await assertSucceeds(
    techDb.collection("bookings").doc("RD-30001").collection("status_history").get()
  );
  await assertSucceeds(
    techDb
      .collection("bookings")
      .doc("RD-30001")
      .collection("status_history")
      .doc("sh_2_in_progress")
      .set(
        validStatusHistory("RD-30001", ALICE_UID, {
          technicianUid: TECH_UID,
          technicianName: "Vikram Malhotra",
          previousStatus: "Requested",
          newStatus: "In Progress",
          statusNote: "Diagnostic & screen replacement started",
          updatedBy: "Vikram Malhotra",
          changedAtMillis: 1750000100000,
        })
      )
  );
  await assertSucceeds(
    techDb
      .collection("bookings")
      .doc("RD-30001")
      .collection("status_history")
      .doc("sh_3_delivered")
      .set(
        validStatusHistory("RD-30001", ALICE_UID, {
          technicianUid: TECH_UID,
          technicianName: "Vikram Malhotra",
          previousStatus: "In Progress",
          newStatus: "Delivered",
          statusNote: "Completed & Tested",
          updatedBy: "Vikram Malhotra",
          changedAtMillis: 1750000200000,
        })
      )
  );

  // History log is immutable on update for non-admins and admins
  await assertFails(
    aliceDb
      .collection("bookings")
      .doc("RD-30001")
      .collection("status_history")
      .doc("sh_1_requested")
      .update({ statusNote: "Tampered", updatedAt: pastTs() })
  );

  // Alice reads full synced status timeline
  const aliceHistSnap = await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-30001").collection("status_history").get()
  );
  if (aliceHistSnap.size !== 3) {
    throw new Error(`Expected 3 status_history entries for Alice, got ${aliceHistSnap.size}`);
  }
});

// --- 8. BOOKING PROOF PHOTOS SUBCOLLECTION SECURITY TESTS ---

function validProofPhoto(photoId, bookingId, userId, overrides = {}) {
  return {
    photoId,
    bookingId,
    userId,
    technicianUid: "tech_vikram_photo",
    mimeType: "image/jpeg",
    imageBase64: "AQIDBAUGBwgJCgsMDQ4PEA==", // valid 24-char Base64 sample
    capturedAtMillis: 1750000000000,
    createdAt: pastTs(),
    updatedAt: pastTs(),
    ...overrides,
  };
}

test("Booking proof_photos subcollection restricts writes to assigned tech/admin and reads to owner/tech/admin", async () => {
  const TECH_UID = "tech_vikram_photo";
  const OTHER_TECH_UID = "tech_rahul_photo";
  const PHOTO_ID = "proof_1750000000000_ab12cd34";
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const otherTechDb = testEnv.authenticatedContext(OTHER_TECH_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("technicians").doc(TECH_UID).set(validTechnicianDoc(TECH_UID, "Vikram Malhotra", true))
  );
  await assertSucceeds(
    adminDb.collection("technicians").doc(OTHER_TECH_UID).set(validTechnicianDoc(OTHER_TECH_UID, "Rahul Sharma", true))
  );

  // Alice creates booking, Admin assigns Vikram
  await assertSucceeds(aliceDb.collection("bookings").doc("RD-40001").set(validBooking(ALICE_UID)));
  await assertSucceeds(
    adminDb.collection("bookings").doc("RD-40001").update({
      status: "Technician Assigned",
      technicianName: "Vikram Malhotra",
      technicianPhone: "+91 98112 34567",
      technicianUid: TECH_UID,
      updatedAt: pastTs(),
    })
  );

  // Customer Alice CANNOT upload proof photos directly
  await assertFails(
    aliceDb
      .collection("bookings")
      .doc("RD-40001")
      .collection("proof_photos")
      .doc(PHOTO_ID)
      .set(validProofPhoto(PHOTO_ID, "RD-40001", ALICE_UID))
  );

  // Unassigned technician Rahul CANNOT upload or read proof photos
  await assertFails(
    otherTechDb
      .collection("bookings")
      .doc("RD-40001")
      .collection("proof_photos")
      .doc(PHOTO_ID)
      .set(validProofPhoto(PHOTO_ID, "RD-40001", ALICE_UID, { technicianUid: OTHER_TECH_UID }))
  );

  // Invalid mimeType or oversized base64 rejected even for assigned technician
  await assertFails(
    techDb
      .collection("bookings")
      .doc("RD-40001")
      .collection("proof_photos")
      .doc(PHOTO_ID)
      .set(validProofPhoto(PHOTO_ID, "RD-40001", ALICE_UID, { mimeType: "application/pdf" }))
  );
  await assertFails(
    techDb
      .collection("bookings")
      .doc("RD-40001")
      .collection("proof_photos")
      .doc(PHOTO_ID)
      .set(validProofPhoto(PHOTO_ID, "RD-40001", ALICE_UID, { imageBase64: "A".repeat(450001) }))
  );

  // Assigned technician Vikram CAN upload compressed proof photo
  await assertSucceeds(
    techDb
      .collection("bookings")
      .doc("RD-40001")
      .collection("proof_photos")
      .doc(PHOTO_ID)
      .set(validProofPhoto(PHOTO_ID, "RD-40001", ALICE_UID))
  );

  // Customer Alice and Admin CAN read the synced proof photo
  const alicePhotos = await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-40001").collection("proof_photos").get()
  );
  if (alicePhotos.size !== 1) {
    throw new Error(`Expected 1 proof photo for Alice, got ${alicePhotos.size}`);
  }
  await assertSucceeds(
    adminDb.collection("bookings").doc("RD-40001").collection("proof_photos").doc(PHOTO_ID).get()
  );

  // Unauthenticated caller, unrelated user Bob, and unassigned tech Rahul CANNOT read proof photos
  await assertFails(unauthDb.collection("bookings").doc("RD-40001").collection("proof_photos").get());
  await assertFails(bobDb.collection("bookings").doc("RD-40001").collection("proof_photos").get());
  await assertFails(otherTechDb.collection("bookings").doc("RD-40001").collection("proof_photos").get());
});

// --- 9. TECHNICIAN EMAIL INVITES & VERIFIED SELF-CLAIM SECURITY TESTS ---

function validTechInvite(inviteId, techId, emailLower, overrides = {}) {
  return {
    inviteId,
    techId,
    emailLower,
    name: "Karan Verma",
    phone: "+91 98111 45678",
    specialty: "Screen & Battery",
    rating: 4.9,
    completedJobs: 0,
    isActive: true,
    createdAt: pastTs(),
    updatedAt: pastTs(),
    ...overrides,
  };
}

test("Technician invites enforce admin-only writes, verified-email query isolation, and secure UID self-claim", async () => {
  const INVITE_ID = "inv_karan_verma_hash";
  const TECH_UID = "tech_karan_uid";
  const EMAIL = "karan.tech@gmail.com";

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedTechDb = testEnv.authenticatedContext(TECH_UID, {
    email: EMAIL,
    email_verified: false,
  }).firestore();
  const karanDb = testEnv.authenticatedContext(TECH_UID, {
    email: EMAIL,
    email_verified: true,
  }).firestore();

  // Customer Alice cannot create invites or probe other invites
  await assertFails(
    aliceDb.collection("technician_invites").doc(INVITE_ID).set(validTechInvite(INVITE_ID, "tech_99", "alice@gmail.com"))
  );

  // Admin creates invite for karan.tech@gmail.com
  await assertSucceeds(
    adminDb.collection("technician_invites").doc(INVITE_ID).set(validTechInvite(INVITE_ID, "tech_99", EMAIL))
  );

  // Alice sees 0 matching invites for her own verified email and cannot list or read Karan's invite
  const aliceOwnQuery = await assertSucceeds(
    aliceDb.collection("technician_invites").where("emailLower", "==", "alice@gmail.com").get()
  );
  if (aliceOwnQuery.size !== 0) {
    throw new Error(`Expected 0 invites for Alice, got ${aliceOwnQuery.size}`);
  }
  await assertFails(aliceDb.collection("technician_invites").get());
  await assertFails(aliceDb.collection("technician_invites").doc(INVITE_ID).get());
  await assertFails(
    aliceDb.collection("technician_invites").where("emailLower", "==", EMAIL).get()
  );

  // Unverified email CANNOT query or claim Karan's invite
  await assertFails(
    unverifiedTechDb.collection("technician_invites").where("emailLower", "==", EMAIL).get()
  );
  await assertFails(
    unverifiedTechDb.collection("technicians").doc(TECH_UID).set({
      uid: TECH_UID,
      techId: "tech_99",
      name: "Karan Verma",
      phone: "+91 98111 45678",
      email: EMAIL,
      inviteId: INVITE_ID,
      specialty: "Screen & Battery",
      rating: 4.9,
      completedJobs: 0,
      isActive: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Verified Karan CAN query his own invite and self-claim /technicians/{TECH_UID}
  const karanInvites = await assertSucceeds(
    karanDb.collection("technician_invites").where("emailLower", "==", EMAIL).get()
  );
  if (karanInvites.size !== 1) {
    throw new Error(`Expected 1 invite for Karan, got ${karanInvites.size}`);
  }

  // Alice cannot hijack Karan's invite to claim technician access
  await assertFails(
    aliceDb.collection("technicians").doc(ALICE_UID).set({
      uid: ALICE_UID,
      techId: "tech_99",
      name: "Karan Verma",
      phone: "+91 98111 45678",
      email: EMAIL,
      inviteId: INVITE_ID,
      specialty: "Screen & Battery",
      rating: 4.9,
      completedJobs: 0,
      isActive: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Verified Karan self-claims cleanly
  await assertSucceeds(
    karanDb.collection("technicians").doc(TECH_UID).set({
      uid: TECH_UID,
      techId: "tech_99",
      name: "Karan Verma",
      phone: "+91 98111 45678",
      email: EMAIL,
      inviteId: INVITE_ID,
      specialty: "Screen & Battery",
      rating: 4.9,
      completedJobs: 0,
      isActive: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});

// --- 10. CROSS-TECHNICIAN SAME-NAME HIJACK & INACTIVE DOC PROBING REGRESSION TESTS ---

test("Same-name technician cannot hijack technicianUid-locked booking, and non-admin cannot get inactive promo code", async () => {
  const TECH_VIKRAM_1 = "tech_vikram_uid_1";
  const TECH_VIKRAM_IMPERSONATOR = "tech_vikram_uid_2";

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tech1Db = testEnv.authenticatedContext(TECH_VIKRAM_1).firestore();
  const impersonatorDb = testEnv.authenticatedContext(TECH_VIKRAM_IMPERSONATOR).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();

  // Admin creates two active technicians who share the same display name
  await assertSucceeds(
    adminDb.collection("technicians").doc(TECH_VIKRAM_1).set(validTechnicianDoc(TECH_VIKRAM_1, "Vikram Malhotra", true))
  );
  await assertSucceeds(
    adminDb.collection("technicians").doc(TECH_VIKRAM_IMPERSONATOR).set(validTechnicianDoc(TECH_VIKRAM_IMPERSONATOR, "Vikram Malhotra", true))
  );

  // Alice creates booking, Admin assigns specifically to TECH_VIKRAM_1
  await assertSucceeds(aliceDb.collection("bookings").doc("RD-50001").set(validBooking(ALICE_UID)));
  await assertSucceeds(
    adminDb.collection("bookings").doc("RD-50001").update({
      status: "Technician Assigned",
      technicianName: "Vikram Malhotra",
      technicianPhone: "+91 98112 34567",
      technicianUid: TECH_VIKRAM_1,
      updatedAt: pastTs(),
    })
  );

  // Original assigned tech reads cleanly
  await assertSucceeds(tech1Db.collection("bookings").doc("RD-50001").get());

  // Same-name second tech MUST be blocked from reading/updating booking, status_history, and proof_photos
  await assertFails(impersonatorDb.collection("bookings").doc("RD-50001").get());
  await assertFails(
    impersonatorDb.collection("bookings").doc("RD-50001").update({
      status: "Out for Doorstep Visit",
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    impersonatorDb.collection("bookings").doc("RD-50001").collection("status_history").get()
  );
  await assertFails(
    impersonatorDb.collection("bookings").doc("RD-50001").collection("proof_photos").get()
  );

  // Admin creates an inactive discount code; customer cannot read it directly by ID
  await assertSucceeds(
    adminDb.collection("discount_codes").doc("HIDDEN500").set({
      code: "HIDDEN500",
      title: "Internal Staff Coupon",
      description: "Deactivated promo",
      discountAmount: 500,
      discountType: "FLAT",
      minOrderValue: 1000,
      isActive: false,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(adminDb.collection("discount_codes").doc("HIDDEN500").get());
  await assertFails(aliceDb.collection("discount_codes").doc("HIDDEN500").get());
});

// --- 11. PROOF PHOTO SCHEME BLOCKING, PAID ONLINE LOCK & ZERO-WARRANTY CLAIM TESTS ---

test("Blocks remote proofPhotoUris schemes, Paid Online tech downgrade, and inspection-only warranty claims", async () => {
  const TECH_UID = "tech_round2_uid";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "NishantJaat58@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("technicians").doc(TECH_UID).set(validTechnicianDoc(TECH_UID, "Arjun Tech", true))
  );

  // Remote HTTP/HTTPS/data/javascript proofPhotoUris blocked on create
  await assertFails(
    aliceDb.collection("bookings").doc("RD-60001").set({
      ...validBooking(ALICE_UID),
      proofPhotoUris: "https://attacker.example/pixel.png",
    })
  );
  await assertFails(
    aliceDb.collection("bookings").doc("RD-60001").set({
      ...validBooking(ALICE_UID),
      proofPhotoUris: "data:image/png;base64,AAAA",
    })
  );

  // Create legitimate UPI Paid Online booking and assign to TECH_UID
  await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-60002").set({
      ...validBooking(ALICE_UID),
      paymentMethod: "UPI Prepay",
      paymentCollectionStatus: "Paid Online",
      paymentReference: "UTR7788990011",
      isInspectionOnly: true,
      warrantyMonths: 0,
    })
  );
  await assertSucceeds(
    adminDb.collection("bookings").doc("RD-60002").update({
      status: "Technician Assigned",
      technicianUid: TECH_UID,
      technicianName: "Arjun Tech",
      updatedAt: pastTs(),
    })
  );

  // Tech CANNOT inject remote URL in proofPhotoUris
  await assertFails(
    techDb.collection("bookings").doc("RD-60002").update({
      proofPhotoUris: "https://tracker.example/beacon.jpg",
      updatedAt: pastTs(),
    })
  );

  // Tech CANNOT overwrite Paid Online back to Pending or COD
  await assertFails(
    techDb.collection("bookings").doc("RD-60002").update({
      paymentCollectionStatus: "Pending",
      updatedAt: pastTs(),
    })
  );

  // Tech completes inspection-only booking while preserving Paid Online
  await assertSucceeds(
    techDb.collection("bookings").doc("RD-60002").update({
      status: "Completed & Tested",
      paymentCollectionStatus: "Paid Online",
      proofPhotoUris: "file:///data/user/0/com.aistudio.repairdekho.tech.nvkxyz/files/proof_photos/proof_1.jpg",
      completedAtMillis: Date.now(),
      updatedAt: pastTs(),
    })
  );

  // Customer CANNOT file a warranty claim on an inspection-only (warrantyMonths: 0) booking
  await assertFails(
    aliceDb.collection("warranty_claims").doc("WC-60002").set({
      claimId: "WC-60002",
      bookingId: "RD-60002",
      userId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "+91 98100 00001",
      deviceModelName: "iPhone 15",
      brandName: "Apple",
      issueDescription: "Attempting claim on zero-warranty inspection visit",
      status: "Submitted",
      resolutionNotes: "",
      createdAtMillis: Date.now(),
      updatedAtMillis: Date.now(),
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Legitimate completed repair (isInspectionOnly: false, warrantyMonths: 6) CAN file warranty claim
  await assertSucceeds(
    aliceDb.collection("bookings").doc("RD-60003").set({
      ...validBooking(ALICE_UID),
      isInspectionOnly: false,
      warrantyMonths: 6,
    })
  );
  await assertSucceeds(
    adminDb.collection("bookings").doc("RD-60003").update({
      status: "Completed & Tested",
      completedAtMillis: Date.now(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("warranty_claims").doc("WC-60003").set({
      claimId: "WC-60003",
      bookingId: "RD-60003",
      userId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "+91 98100 00001",
      deviceModelName: "iPhone 15",
      brandName: "Apple",
      issueDescription: "Touch dead zone returned after 10 days",
      status: "Submitted",
      resolutionNotes: "",
      createdAtMillis: Date.now(),
      updatedAtMillis: Date.now(),
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});
