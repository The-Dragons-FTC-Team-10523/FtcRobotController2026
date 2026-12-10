package org.firstinspires.ftc.teamcode.TeamCode.Teleop;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Cameras;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.RobotClass;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.alliance;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;

import java.util.ArrayList;
import java.util.List;
@Config
@TeleOp(name = "Shooter Tuning", group = "TeleOp")
public class ShooterTuning extends LinearOpMode {
    public RobotClass robotClass;
    public Turret turret;
    public Intake intake;
    public Cameras cam;
    public double RPM = 2000;
    static final double TICKS_PER_REV = 28.0;
    public double targetVelocity;
    List<AprilTagDetection> currentDetections = new ArrayList<>();
    List<AprilTagDetection> lastDetections = new ArrayList<>();
    public double range;
    public double pollenCurrentPosition;
    public double kV = 1;


    @Override
    public void runOpMode() throws InterruptedException {
        robotClass = new RobotClass(hardwareMap);
        turret = new Turret(hardwareMap);
        intake = new Intake(hardwareMap);
        cam = new Cameras(hardwareMap, alliance.BLUE);
        waitForStart();
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        while (opModeIsActive()) {
            targetVelocity = (RPM / 60.0) * TICKS_PER_REV;
            turret.flyPollen.setVelocity(targetVelocity);

            currentDetections = cam.getDetections();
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
                        telemetry.addLine("Cluster Detected:" + clusterDet.metadata.name + " " + clusterDet.percentClusterFound + "%");
                        if (clusterDet.ftcPose != null) {
                            if ("RED AUDIENCE".equals(clusterDet.metadata.name) || "RED SCORING".equals(clusterDet.metadata.name)) {
                                range = clusterDet.ftcPose.range;
                                if (-90 < clusterDet.ftcPose.pitch && clusterDet.ftcPose.pitch < 0) { //!!! angle of camera????
                                    if (clusterDet.ftcPose.x > -.5) {
                                        pollenCurrentPosition = turret.pollenServos.getPositionLeader();
                                        turret.pollenServos.setPosition(pollenCurrentPosition + .05);//moves right
                                    } else if (clusterDet.ftcPose.x < .5) {
                                        pollenCurrentPosition = turret.pollenServos.getPositionLeader();
                                        turret.pollenServos.setPosition(pollenCurrentPosition - .05); //moves left
                                    } else {
                                        telemetry.addLine("centered AprilTag");
                                    }
                                }
                            }
                        }
                    }
                }
            }

            telemetry.addData("Target Velocity", targetVelocity);
            telemetry.addData("Actual Velocity", ((turret.flyPollen.getVelocity() / TICKS_PER_REV) * 60.0));
            telemetry.addData("range", String.format("%.2f" ,range));

            telemetry.addData("current kV", kV);
            telemetry.addData("current kP", turret.pollenPID.p);

        }

    }
}
