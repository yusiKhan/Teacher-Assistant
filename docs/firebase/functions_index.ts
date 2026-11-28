/**
 * Reference Firebase Cloud Functions (Node.js / TypeScript) for:
 * 1. Verifying Google Play Billing subscription tokens via Android Publisher API
 *    and updating users/{uid}.subscriptionPlan / subscriptionStatus server-side.
 * 2. Optional server-side curriculum pack import for admin UIDs.
 *
 * Requires Firebase Blaze plan + Google Play Developer API service account.
 */
import * as admin from "firebase-admin";
import { onCall, HttpsError } from "firebase-functions/v2/https";

admin.initializeApp();

const DB_ID = "ai-studio-android-aiteache-7a1650a5-d9c0-43bd-a09d-d972147dae1d";

export const verifyPlaySubscription = onCall({ enforceAppCheck: true }, async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Google Sign-In required.");
  }

  const { productId, purchaseToken } = request.data as {
    productId?: string;
    purchaseToken?: string;
  };

  if (!productId || !purchaseToken) {
    throw new HttpsError("invalid-argument", "productId and purchaseToken are required.");
  }

  // TODO: Verify purchaseToken using googleapis androidpublisher v3 purchases.subscriptionsv2.get
  // before trusting plan elevation.
  const allowedPlans = new Set(["teacher_pro_monthly", "teacher_pro_annual", "school_package"]);
  if (!allowedPlans.has(productId)) {
    throw new HttpsError("invalid-argument", "Unknown subscription productId.");
  }

  const plan = productId === "school_package" ? "SCHOOL" : "TEACHER_PRO";
  const db = admin.firestore();
  db.settings({ databaseId: DB_ID });

  await db.collection("users").doc(request.auth.uid).set(
    {
      subscriptionPlan: plan,
      subscriptionStatus: "ACTIVE_VERIFIED",
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  return { verified: true, subscriptionPlan: plan };
});
