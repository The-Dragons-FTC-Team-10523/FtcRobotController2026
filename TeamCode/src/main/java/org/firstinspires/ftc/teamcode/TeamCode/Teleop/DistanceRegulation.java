package org.firstinspires.ftc.teamcode.TeamCode.Teleop;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Cameras;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.RobotClass;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.alliance;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;

@TeleOp(name = "DistanceRegulation", group = "TeleOp")
public class DistanceRegulation extends LinearOpMode {

    public RobotClass robotClass;
    public Turret turret;
    public Cameras cams;
    public Intake intake;

    double[] wheelSpeeds = {0, 0, 0, 0};
    static final double TICKS_PER_REV = 28.0;
    static final double MAX_TICKS_PER_SEC = 2800.0;

    // Distance Regulation Calibration Constants (Inches & RPM)
    static final double MIN_DISTANCE_INCHES = 20.0;
    static final double MAX_DISTANCE_INCHES = 120.0;
    static final double MIN_TARGET_RPM = 1500.0;
    static final double MAX_TARGET_RPM = 5500.0;
    static final double DEFAULT_MANUAL_RPM = 4500.0;

    private boolean autoDistanceMode = true;
    private double lastKnownDistance = -1.0;

    @Override
    public void runOpMode() {
        robotClass = new RobotClass(hardwareMap);
        turret = new Turret(hardwareMap);
        intake = new Intake(hardwareMap);
        cams = new Cameras(hardwareMap, alliance.BLUE);

        // CRITICAL FLYWHEEL SAFETY: Use FLOAT not BRAKE.
        if (turret.flyPollen != null) {
            turret.flyPollen.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            turret.flyPollen.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }
        if (turret.flyNectar != null) {
            turret.flyNectar.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            turret.flyNectar.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }

        telemetry.addData("Status", "Dual Flywheels, Intake & AprilTag Multi-Cluster Camera Ready.");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {
            if (gamepad1.start) {
                robotClass.resetOdo();
            }

            double y = -gamepad1.left_stick_y;
            double x = gamepad1.left_stick_x;
            double rx = gamepad1.right_stick_x;

            double heading = robotClass.getHeading(AngleUnit.RADIANS);

            double rotX = x * Math.cos(heading) - y * Math.sin(heading);
            double rotY = x * Math.sin(heading) + y * Math.cos(heading);

            wheelSpeeds[0] = (rotY + rotX + rx); // FRONT_LEFT
            wheelSpeeds[1] = (rotY - rotX + rx); // BACK_LEFT
            wheelSpeeds[2] = (rotY - rotX - rx); // FRONT_RIGHT
            wheelSpeeds[3] = (rotY + rotX - rx); // BACK_RIGHT

            wheelSpeeds[0] /= 1.0126;
            wheelSpeeds[1] /= 1.0;
            wheelSpeeds[2] /= 1.0457;
            wheelSpeeds[3] /= 1.0116;

            double largest = 1.0;
            for (double speed : wheelSpeeds) {
                largest = Math.max(largest, Math.abs(speed));
            }

            robotClass.frontLeft.setPower(wheelSpeeds[0] / largest);
            robotClass.backLeft.setPower(wheelSpeeds[1] / largest);
            robotClass.frontRight.setPower(wheelSpeeds[2] / largest);
            robotClass.backRight.setPower(wheelSpeeds[3] / largest);
            // Toggle Auto-Distance Mode using gamepad1.x
            if (gamepad1.x) {
                autoDistanceMode = !autoDistanceMode;
                sleep(250);
            }

            // Retrieve AprilTag multi-cluster detection
            AprilTagClusterDetection clusterDet = cams.getPrimaryClusterDetection();
            double currentDistance = -1.0;
            String clusterInfo = "No Cluster";
            float clusterPercent = 0.0f;

            if (clusterDet != null && clusterDet.ftcPose != null) {
                currentDistance = clusterDet.ftcPose.range;
                lastKnownDistance = currentDistance;
                clusterPercent = clusterDet.percentClusterFound;
                if (clusterDet.metadata != null) {
                    clusterInfo = clusterDet.metadata.name;
                }
            } else {
                // Fallback: check general single/multi detection distance if clusterDet null
                currentDistance = cams.getTargetDistanceInches();
                if (currentDistance > 0) {
                    lastKnownDistance = currentDistance;
                }
            }

            double targetRPM = 0.0;

            // Determine Target RPM based on distance regulation and driver controls
            if (gamepad1.a) {
                if (autoDistanceMode && currentDistance > 0) {
                    // Multi-AprilTag Cluster distance-regulated RPM
                    targetRPM = calculateRPMFromDistance(currentDistance);
                } else if (autoDistanceMode && lastKnownDistance > 0) {
                    // Fallback to last known distance if cluster briefly obscured
                    targetRPM = calculateRPMFromDistance(lastKnownDistance);
                } else {
                    // Manual default speed when no cluster in view or auto mode off
                    targetRPM = DEFAULT_MANUAL_RPM;
                }
            } else if (gamepad1.b) {
                // Max speed override button
                targetRPM = (MAX_TICKS_PER_SEC / TICKS_PER_REV) * 60.0;
            } else {
                targetRPM = 0.0;
            }

            // Convert Target RPM to Motor Velocity (Ticks per Second)
            double targetVelTicksPerSec = (targetRPM / 60.0) * TICKS_PER_REV;

            if (turret.flyPollen != null) {
                turret.flyPollen.setVelocity(-targetVelTicksPerSec);
            }
            if (turret.flyNectar != null) {
                double targetVelY = gamepad1.y ? MAX_TICKS_PER_SEC : 0.0;
                turret.flyNectar.setVelocity(-targetVelY);
            }

            // Intake Controls
            if (intake.intakeMotor != null) {
                intake.intakeMotor.setPower(gamepad1.left_bumper ? -1.0 : 0.0);
            }
            if (intake.transferMotor != null) {
                intake.transferMotor.setPower(gamepad1.right_bumper ? 1.0 : 0.0);
            }

            // Motor Velocity / RPM Calculations for Telemetry
            double currentRpmPollen = turret.flyPollen != null ? (turret.flyPollen.getVelocity() / TICKS_PER_REV) * 60.0 : 0.0;
            double currentRpmNectar = turret.flyNectar != null ? (turret.flyNectar.getVelocity() / TICKS_PER_REV) * 60.0 : 0.0;

            // Telemetry Outputs
            telemetry.addData("Heading (Deg)", "%.1f", robotClass.getHeading(AngleUnit.DEGREES));
            telemetry.addData("Control Mode (Press X to Toggle)", autoDistanceMode ? "AUTO (Cluster Regulated)" : "MANUAL");
            if (currentDistance > 0) {
                telemetry.addData("AprilTag Cluster", "%s (Found: %.0f%%) | Range: %.1f in", clusterInfo, clusterPercent, currentDistance);
            } else if (lastKnownDistance > 0) {
                telemetry.addData("AprilTag Cluster", "LOST (Last Range: %.1f in)", lastKnownDistance);
            } else {
                telemetry.addData("AprilTag Cluster", "NO CLUSTER DETECTED");
            }

            telemetry.addData("Flywheel Pollen (A Pressed: " + gamepad1.a + ")", "Target: %.0f RPM | Actual: %.0f RPM", targetRPM, currentRpmPollen);
            telemetry.addData("Flywheel Nectar (Y Pressed: " + gamepad1.y + ")", "Actual: %.0f RPM", currentRpmNectar);
            telemetry.update();
        }
    }
    public double calculateRPMFromDistance(double distanceInches) {
        if (distanceInches <= MIN_DISTANCE_INCHES) {
            return MIN_TARGET_RPM;
        }
        if (distanceInches >= MAX_DISTANCE_INCHES) {
            return MAX_TARGET_RPM;
        }

        // Linear interpolation formula:
        // RPM = MIN_RPM + (distance - MIN_DIST) * (MAX_RPM - MIN_RPM) / (MAX_DIST - MIN_DIST)
        double scale = (distanceInches - MIN_DISTANCE_INCHES) / (MAX_DISTANCE_INCHES - MIN_DISTANCE_INCHES);
        return MIN_TARGET_RPM + scale * (MAX_TARGET_RPM - MIN_TARGET_RPM);
    }
}
