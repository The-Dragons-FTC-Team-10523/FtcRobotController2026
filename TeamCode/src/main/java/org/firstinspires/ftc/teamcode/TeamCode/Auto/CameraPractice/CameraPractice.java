package org.firstinspires.ftc.teamcode.TeamCode.Auto.CameraPractice;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Cameras;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.alliance;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagSingleDetection;
//import com.pedropathing.follower.Follower;
//import org.firstinspires.ftc.teamcode.TeamCode.pedro.Constants;

import java.util.ArrayList;
import java.util.List;


public class CameraPractice extends LinearOpMode {
    Cameras cams;
    //Turret turret;
    List<AprilTagDetection> currentDetections = new ArrayList<>();
    List<AprilTagDetection> lastDetections = new ArrayList<>();
    private final alliance alliance;
    String correctMetadata;
    public CameraPractice(alliance alliance) {
        this.alliance = alliance;
    }

    @Override
    public void runOpMode() throws InterruptedException {
        cams = new Cameras(hardwareMap, alliance);
        //turret = new Turret(hardwareMap);

        telemetry.addData("Camera Initialized", cams.camInitialized);
        telemetry.update();

        waitForStart();
        while (opModeIsActive()) {
            currentDetections = cams.getDetections();
            if (!currentDetections.isEmpty()) {
                lastDetections = currentDetections;
            }

            telemetry.addLine("---Camera---");
            if (lastDetections.isEmpty()) {
                telemetry.addLine("No detections yet");
            } else {
                for (AprilTagDetection detection : lastDetections) {
                    if (detection instanceof AprilTagClusterDetection) {
                        AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
                        if (clusterDet.metadata != null) {
                            telemetry.addLine("Cluster Detected:" + clusterDet.metadata.name + " " + clusterDet.percentClusterFound + "%");
                            if (clusterDet.ftcPose != null) {
                                telemetry.addLine("XYZ:" + String.format("%.2f", clusterDet.ftcPose.x) + " " + String.format("%.2f" ,clusterDet.ftcPose.y) + " " + String.format("%.2f" ,clusterDet.ftcPose.z));
                                telemetry.addLine("PRY:" + String.format("%.2f" ,clusterDet.ftcPose.pitch) + " " + String.format("%.2f" ,clusterDet.ftcPose.roll) + " " + String.format("%.2f" ,clusterDet.ftcPose.yaw));
                                telemetry.addLine("RBE:" + String.format("%.2f" ,clusterDet.ftcPose.range) + " " + String.format("%.2f" ,clusterDet.ftcPose.bearing) + " " + String.format("%.2f" ,clusterDet.ftcPose.elevation));
                            }
                            //if (alliance == alliance.RED){
                                if ("RED AUDIENCE".equals(clusterDet.metadata.name) || "RED SCORING".equals(clusterDet.metadata.name)) {
                                    if (clusterDet.ftcPose != null && 90 < clusterDet.ftcPose.roll && clusterDet.ftcPose.roll < -90) {
                                        telemetry.addLine("Correct Cell Aimed");
                                        correctMetadata =clusterDet.metadata.name;
                                    }
                                }
//                            } else if (alliance == alliance.BLUE) {
//                                if ("BLUE AUDIENCE".equals(clusterDet.metadata.name) || "BLUE SCORING".equals(clusterDet.metadata.name)) {
//                                    if (clusterDet.ftcPose != null && -90 < clusterDet.ftcPose.roll && clusterDet.ftcPose.roll < 90) {
//                                        telemetry.addLine("Correct Cell Aimed");
//                                        correctMetadata = clusterDet.metadata.name;
//                                    }
//                                }
//                            }
//                            cams.aimPollenTurret(correctMetadata);

                        }
                    } else if (detection instanceof AprilTagSingleDetection) {
                        AprilTagSingleDetection singleDet = (AprilTagSingleDetection) detection;
                        if (singleDet.metadata != null) {
                            telemetry.addLine("Tag Detected: " + singleDet.metadata.name + " (ID: " + singleDet.id + ")");
                            if (singleDet.ftcPose != null) {
                                telemetry.addLine("XYZ:" + singleDet.ftcPose.x + " " + singleDet.ftcPose.y + " " + singleDet.ftcPose.z);
                                telemetry.addLine("PRY:" + singleDet.ftcPose.pitch + " " + singleDet.ftcPose.roll + " " + singleDet.ftcPose.yaw);
                                telemetry.addLine("RBE:" + singleDet.ftcPose.range + " " + singleDet.ftcPose.bearing + " " + singleDet.ftcPose.elevation);
                            }
                        } else {
                            telemetry.addLine("Tag Detected ID: " + singleDet.id);
                        }
                    }
                }
            }
            telemetry.update();
        }

        if (cams != null) {
            cams.stop();
            telemetry.addLine("stopped");
        }
    }
}
