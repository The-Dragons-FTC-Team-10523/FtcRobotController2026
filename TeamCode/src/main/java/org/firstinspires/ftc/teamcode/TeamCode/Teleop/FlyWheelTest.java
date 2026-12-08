package org.firstinspires.ftc.teamcode.TeamCode.Teleop;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Cameras;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.RobotClass;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;

import java.util.ArrayList;
import java.util.List;

@TeleOp(name = "FlyWheelTest", group = "TeleOp")
public class FlyWheelTest extends LinearOpMode {
    //connected to the subsystem

    public RobotClass robotClass;
    public Turret turret;
    public Intake intake;
    public Cameras cams;
    //Turret turret;
    List<AprilTagDetection> currentDetections = new ArrayList<>();
    List<AprilTagDetection> lastDetections = new ArrayList<>();
    // Bare 5000-series motor resolution is exactly 28 ticks per revolution
    static final double TICKS_PER_REV = 28.0;//how sure are you about this number???
    //Ticks per second (target rpm/ 60) * ticks per revolution
    // Max theoretical speed is 6000 RPM -> 100 revs per second -> 2800 ticks/sec
    double targetRPM = 500;

    @Override
    public void runOpMode() {
        // Map two flywheel motors
        turret = new Turret(hardwareMap);
        // CRITICAL FLYWHEEL SAFETY: Use FLOAT instead of BRAKE.
        turret.flyPollen.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        turret.flyNectar.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        // Set to closed-loop velocity control mode
        turret.flyPollen.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        turret.flyNectar.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        telemetry.addData("Status", "Dual Flywheels Configured. A = FlyWheel1, Y = FlyWheel2.");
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
                                telemetry.addLine("XYZ:" + String.format("%.2f", clusterDet.ftcPose.x) + " " + String.format("%.2f", clusterDet.ftcPose.y) + " " + String.format("%.2f", clusterDet.ftcPose.z));
                                telemetry.addLine("PRY:" + String.format("%.2f", clusterDet.ftcPose.pitch) + " " + String.format("%.2f", clusterDet.ftcPose.roll) + " " + String.format("%.2f", clusterDet.ftcPose.yaw));
                                telemetry.addLine("RBE:" + String.format("%.2f", clusterDet.ftcPose.range) + " " + String.format("%.2f", clusterDet.ftcPose.bearing) + " " + String.format("%.2f", clusterDet.ftcPose.elevation));
                                telemetry.addLine("Range" + String.format("%.2f", clusterDet.ftcPose.range));
                            }
                        }
                    }
                }
            }
            intake.intakeMotor.setPower(gamepad1.left_bumper ? -1.0 : 0.0);
            intake.transferMotor.setPower(gamepad1.right_bumper ? 1.0 : 0.0);
            turret.flyPollen.setVelocity(gamepad1.a ? (targetRPM / TICKS_PER_REV) * 60 : 0.0);
            if (gamepad1.yWasPressed()) {
                targetRPM += 10;
            }else if (gamepad1.bWasPressed()) {
                targetRPM -= 10;
            }

            double currentRpmA = (turret.flyPollen.getVelocity() / TICKS_PER_REV) * 60.0;

            telemetry.addData("Heading (Deg)", "%.1f", robotClass.getHeading(AngleUnit.DEGREES));
            telemetry.addData("FlyWheel 1 (A)", "Target: %.0f RPM | Actual: %.0f RPM", ( targetRPM/ TICKS_PER_REV) * 60.0, currentRpmA);
            telemetry.update();
        }
    }
}
