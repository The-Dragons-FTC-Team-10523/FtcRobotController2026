package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;

import android.util.Size;

import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import org.opencv.core.Core;

import java.util.ArrayList;
import java.util.List;

public class Cameras {

    public AprilTagProcessor cam;
    public VisionPortal visionPortal;

    Turret turret;
    public alliance alliance;
    public boolean camInitialized;
    double pollenCurrentPosition;

    public Cameras(HardwareMap hardwareMap, alliance alliance) {
        turret = new Turret(hardwareMap);
        this.alliance = alliance;
        // Initialize  Camerax
        try {
            cam = new AprilTagProcessor.Builder()
                    .setTagLibrary(AprilTagGameDatabase.getCurrentGameTagLibrary())
                    .setDrawTagID(true)
                    .setDrawAxes(true)
                    .setDrawTagOutline(true)
                    .build();
            visionPortal = new VisionPortal.Builder()
                    .setCamera(hardwareMap.get(WebcamName.class, "cam"))
                    .addProcessor(cam)
                    .setCameraResolution(new Size(1280, 800))
                    .setStreamFormat(VisionPortal.StreamFormat.MJPEG)
                    .enableLiveView(true)
                    .build();
            camInitialized = true;
        } catch (Exception e) {
            camInitialized = false;
        }

    }

    public List<AprilTagDetection> getDetections() {
        if (camInitialized && cam != null) {
            return cam.getDetections();
        }
        return new ArrayList<>();
    }
    public AprilTagClusterDetection getPrimaryClusterDetection() {
        List<AprilTagDetection> detections = getDetections();
        for (AprilTagDetection detection : detections) {
            if (detection instanceof AprilTagClusterDetection) {
                AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
                if (clusterDet.ftcPose != null) {
                    return clusterDet;
                }
            }
        }
        return null;
    }
    public AprilTagClusterDetection getClusterDetection(String clusterName) {
        List<AprilTagDetection> detections = getDetections();
        for (AprilTagDetection detection : detections) {
            if (detection instanceof AprilTagClusterDetection) {
                AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
                if (clusterDet.metadata != null && clusterDet.ftcPose != null) {
                    if (clusterName == null || clusterName.isEmpty() || clusterName.equalsIgnoreCase(clusterDet.metadata.name) || clusterName.equalsIgnoreCase(clusterDet.metadata.shortName)) {
                        return clusterDet;
                    }
                }
            }
        }
        return null;
    }
    public static final int GOAL_TAG_ID = -1;   // set to your goal tag's ID, or leave -1 to accept any tag

    public double getTargetBearingDeg() {
        // Prefer the cluster
        AprilTagClusterDetection clusterDet = getPrimaryClusterDetection();
        if (clusterDet != null && clusterDet.ftcPose != null) {
            return clusterDet.ftcPose.bearing;
        }
        // Fall back to a single tag
        for (AprilTagDetection detection : getDetections()) {
            if (detection == null || detection.ftcPose == null) continue;
            if (GOAL_TAG_ID >= 0 && detection.id != GOAL_TAG_ID) continue;
            return detection.ftcPose.bearing;
        }
        return Double.NaN;   // not -1, because a negative bearing is a valid value
    }
    public double getTargetDistanceInches() {
        // Prefer cluster detections first (multi-tag)
        AprilTagClusterDetection clusterDet = getPrimaryClusterDetection();
        if (clusterDet != null && clusterDet.ftcPose != null) {
            return clusterDet.ftcPose.range;
        }

        // Fallback to any general AprilTag detection
        List<AprilTagDetection> detections = getDetections();
        for (AprilTagDetection detection : detections) {
            if (detection != null && detection.ftcPose != null) {
                return detection.ftcPose.range;
            }
        }
        return -1.0;
    }
    public double getClusterDistanceInches(String clusterName) {
        AprilTagClusterDetection clusterDet = getClusterDetection(clusterName);
        if (clusterDet != null && clusterDet.ftcPose != null) {
            return clusterDet.ftcPose.range;
        }
        return -1.0;
    }


    public void stop() {
        if (visionPortal != null) {
            try {
                visionPortal.close();
            } catch (Exception ignored) {}
        }
    }
//    public void aimPollenTurret(String metadata){
//        List<AprilTagDetection> detections = getDetections();
//        for (AprilTagDetection detection : detections) {
//            if (detection instanceof AprilTagClusterDetection) {
//                AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
//                if (clusterDet.metadata != null && metadata.equals(clusterDet.metadata.name)) {
//                    if (clusterDet.ftcPose != null) {
//                        while (clusterDet.ftcPose.x > .5) {
//                            pollenCurrentPosition = turret.pollenServos.getPositionLeader();
//                            turret.pollenServos.setPosition(pollenCurrentPosition + .05);
//                        } while (clusterDet.ftcPose.x < -.5) {
//                            pollenCurrentPosition = turret.pollenServos.getPositionLeader();
//                            turret.pollenServos.setPosition(pollenCurrentPosition - .05);
//                            //turret.pollenServos.setPower(-.5); // moves left
//                        }
//                    }
//                }
//            }
//        }
//    }
//    public void
}
