package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;

import android.util.Size;

import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
//import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;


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


    public void stop() {
        if (visionPortal != null) {
            try {
                visionPortal.close();
            } catch (Exception ignored) {}
        }
    }
    public void aimPollenTurret(String metadata){
        List<AprilTagDetection> detections = getDetections();
        for (AprilTagDetection detection : detections) {
            if (detection instanceof AprilTagClusterDetection) {
                AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
                if (clusterDet.metadata != null && metadata.equals(clusterDet.metadata.name)) {
                    if (clusterDet.ftcPose != null) {
                        while (clusterDet.ftcPose.x > .5) {
                            pollenCurrentPosition = turret.pollenServos.getPositionLeader();
                            turret.pollenServos.setPosition(pollenCurrentPosition + .05);
                        } while (clusterDet.ftcPose.x < -.5) {
                            pollenCurrentPosition = turret.pollenServos.getPositionLeader();
                            turret.pollenServos.setPosition(pollenCurrentPosition - .05);
                            //turret.pollenServos.setPower(-.5); // moves left
                        }
                    }
                }
            }
        }
    }
//    public void
}
