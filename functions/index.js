const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

exports.onReportCreated = functions.firestore
    .document("reports/{reportId}")
    .onCreate(async (snap, context) => {
      const report = snap.data();
      const reportId = context.params.reportId;

      const animalType = report?.animalType || "Wild animal";

      const message = {
        topic: "wildlife_alerts",
        notification: {
          title: "Wildlife Alert",
          body: `${animalType} reported nearby`,
        },
        data: {
          reportId: String(reportId),
          animalType: String(report?.animalType || ""),
          latitude: String(report?.latitude || ""),
          longitude: String(report?.longitude || ""),
          createdBy: String(report?.createdBy || ""),
        },
        android: {
          priority: "high",
        },
      };

      await admin.messaging().send(message);
      console.log(`Topic alert sent for report ${reportId}`);
      return null;
    });