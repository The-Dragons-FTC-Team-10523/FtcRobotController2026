package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;

import android.util.Size;

import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagLibrary;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.ArrayList;
import java.util.List;

public class Cameras {

    public AprilTagProcessor cam;
    public VisionPortal visionPortal;

    public alliance alliance;
    public boolean camInitialized;
    private String targetClusterName = null; // null = accept any cluster

    public Cameras(HardwareMap hardwareMap, alliance alliance) {
        this(hardwareMap, alliance, AprilTagGameDatabase.getCurrentGameTagLibrary());
    }

    public Cameras(HardwareMap hardwareMap, alliance alliance, AprilTagLibrary tagLibrary) {
        this.alliance = alliance;
        try {
            cam = new AprilTagProcessor.Builder()
                    .setTagLibrary(tagLibrary)
                    .setDrawTagID(true)
                    .setDrawAxes(true)
                    .setDrawTagOutline(true)
                    .build();
            visionPortal = new VisionPortal.Builder()
                    .setCamera(hardwareMap.get(WebcamName.class, "cam"))
                    .addProcessor(cam)
                    .setCameraResolution(new Size(1280, 800))
                    .setStreamFormat(VisionPortal.StreamFormat.MJPEG)
                    .enableLiveView(false)
                    .build();
            camInitialized = true;
        } catch (Exception e) {
            camInitialized = false;
        }
    }

    /** Set a specific cluster name or shortName to prioritize, or null/empty for any cluster. */
    public void setTargetCluster(String clusterName) {
        this.targetClusterName = (clusterName == null || clusterName.trim().isEmpty())
                ? null
                : clusterName.trim();
    }

    public String getTargetCluster() {
        return targetClusterName;
    }

    public List<AprilTagDetection> getDetections() {
        if (camInitialized && cam != null) {
            return cam.getDetections();
        }
        return new ArrayList<>();
    }

    public AprilTagClusterDetection getPrimaryClusterDetection() {
        if (targetClusterName != null) {
            return getClusterDetection(targetClusterName);
        }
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
                    if (clusterName == null || clusterName.isEmpty()
                            || clusterName.equalsIgnoreCase(clusterDet.metadata.name)
                            || clusterName.equalsIgnoreCase(clusterDet.metadata.shortName)) {
                        return clusterDet;
                    }
                }
            }
        }
        return null;
    }

    public double getTargetBearingDeg() {
        AprilTagClusterDetection clusterDet = getPrimaryClusterDetection();
        if (clusterDet != null && clusterDet.ftcPose != null) {
            return clusterDet.ftcPose.bearing;
        }
        for (AprilTagDetection detection : getDetections()) {
            if (detection == null || detection.ftcPose == null) continue;
            return detection.ftcPose.bearing;
        }
        return Double.NaN;
    }

    public double getTargetDistanceInches() {
        AprilTagClusterDetection clusterDet = getPrimaryClusterDetection();
        if (clusterDet != null && clusterDet.ftcPose != null) {
            return clusterDet.ftcPose.range;
        }
        for (AprilTagDetection detection : getDetections()) {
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
}