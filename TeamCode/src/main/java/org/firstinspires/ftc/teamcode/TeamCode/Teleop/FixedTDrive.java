package org.firstinspires.ftc.teamcode.TeamCode.Teleop;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.ExposureControl;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.GainControl;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Cameras;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.RobotClass;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.alliance;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@TeleOp(name = "FixedTDrive", group = "TeleOp")
public class FixedTDrive extends LinearOpMode {

    public RobotClass robotClass;
    public Turret turret;
    public Intake intake;

    static final double SERVO_RANGE_DEG = 320.0;
    static final double TURRET_GAIN = 0.8;
    static final double TURRET_DEADBAND_DEG = 2.0;
    static final double TURRET_DIR = -1.0;
    static final double MAX_STEP_DEG = 20.0;
    static final double MAX_VALID_BEARING_DEG = 45.0;
    static final int FRAMES_TO_SKIP_AFTER_MOVE = 1;
    static final double NECTAR_TURRET_PER_SERVO = 0.667;   // from the calibration test
    static final double POLLEN_TURRET_PER_SERVO = 0.333;
    static final double POLLEN_DIR = 1.0;                // -1.0 if pollen mirrors nectar
    static final double POLLEN_OFFSET = 0.0;

    private double nectarPos = 0.5;
    private long lastFrameNano = 0;
    private int framesToSkip = 0;
    static final double TURRET_MIN_POS = 0.05;
    static final double TURRET_MAX_POS = 0.95;
    static final double TURRET_STEP = 0.004;
    static final boolean TURRET_TRACKING_ENABLED = false;
    private boolean adjustingPollenTurret = false; // false = Nectar, true = Pollen
    private boolean prevBack = false;

    double[] wheelSpeeds = {0, 0, 0, 0};
    static final double TICKS_PER_REV = 28.0;
    static final double MAX_TICKS_PER_SEC = 2800.0;

    // Separate Distance Regulation Tables (Inches & RPM) for Pollen and Nectar
    static final double DEFAULT_MANUAL_POLLEN_RPM = 4500.0;
    static final double[] POLLEN_DIST_TABLE = {20, 40, 60, 80, 100, 120};              // inches
    static final double[] POLLEN_RPM_TABLE  = {4250, 4250, 4250, 4250, 4250, 4250};    // replace with measured values

    static final double DEFAULT_MANUAL_NECTAR_RPM = 4500.0;
    static final double[] NECTAR_DIST_TABLE = {20, 40, 60, 80, 100, 120};              // inches
    static final double[] NECTAR_RPM_TABLE  = {4000, 4000, 4000, 4000, 4000, 4000};    // replace with measured values

    // Fallback distance (inches) used in auto-distance mode
    static final double DEFAULT_AUTO_DISTANCE_IN = 60.0;

    private double rpmOffset = 0.0;
    private boolean prevDpadUp = false;
    private boolean prevDpadDown = false;
    private boolean prevX = false;
    static final double RPM_STEP = 100.0;
    static final double MAX_FLYWHEEL_RPM = (MAX_TICKS_PER_SEC / TICKS_PER_REV) * 60.0; // 6000

    private boolean autoDistanceMode = true;
    Cameras cams;
    //Turret turret;
    public double currentServoPosPollen;
    public double currentServoPosNectar;
    List<AprilTagDetection> currentDetections = new ArrayList<>();
    List<AprilTagDetection> lastDetections = new ArrayList<>();
    String correctMetadata;
    public static double SERVO_STEP = 0.05;  // servo change per loop
    public static double X_DEADBAND = 0.5;   // how close to centered counts as "centered"

    @Override
    public void runOpMode() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        robotClass = new RobotClass(hardwareMap);
        turret = new Turret(hardwareMap);
        intake = new Intake(hardwareMap);
//        cams = new Cameras(hardwareMap, alliance.BLUE);

        // CRITICAL FLYWHEEL SAFETY & VELOCITY PIDF CONFIGURATION: Use FLOAT, REVERSE direction & tuned PIDF
        turret.initiateFlywheels();

        telemetry.addData("Status", "FixedTDrive Initialized: Gamepad 1 = Chassis, Gamepad 2 = Shooter, Intake & FlowerServos.");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {


            if (gamepad1.start) {
                robotClass.resetOdo();
            }

            // Gamepad 1 Chassis Drive Controls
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

            // Gamepad 2 Controls: Toggle Auto-Distance Mode using gamepad2.x
            boolean xPressed = gamepad2.x || gamepad1.x;
            if (xPressed && !prevX) {
                autoDistanceMode = !autoDistanceMode;
            }
            prevX = xPressed;

            // Switch which turret D-pad Left/Right moves using gamepad2.back
            boolean backPressed = gamepad2.back || gamepad1.back;
            if (backPressed && !prevBack) {
                adjustingPollenTurret = !adjustingPollenTurret;
            }
            prevBack = backPressed;

            // D-pad Up/Down adjusts RPM trim on Gamepad 2 (or Gamepad 1 fallback)
            boolean dpadUp = gamepad2.dpad_up || gamepad1.dpad_up;
            boolean dpadDown = gamepad2.dpad_down || gamepad1.dpad_down;
            if (dpadUp && !prevDpadUp) {
                rpmOffset += RPM_STEP;
            }
            if (dpadDown && !prevDpadDown) {
                rpmOffset -= RPM_STEP;
            }
            prevDpadUp = dpadUp;
            prevDpadDown = dpadDown;

            // Gamepad 2 Shooter Motor Controls: Pollen (A / B) and Nectar (Y / B)
            boolean btnA = gamepad2.a || gamepad1.a;
            boolean btnY = gamepad2.y || gamepad1.y;
            boolean btnB = gamepad2.b || gamepad1.b;

            double targetPollenRPM = 0.0;
            if (btnA) {
                double basePollenRPM = autoDistanceMode
                        ? turret.calculateRPMFromDistance(DEFAULT_AUTO_DISTANCE_IN, POLLEN_DIST_TABLE, POLLEN_RPM_TABLE)
                        : DEFAULT_MANUAL_POLLEN_RPM;
                targetPollenRPM = Math.max(0.0, Math.min(MAX_FLYWHEEL_RPM, basePollenRPM + rpmOffset));
            } else if (btnB) {
                targetPollenRPM = MAX_FLYWHEEL_RPM;
            }

            double targetNectarRPM = 0.0;
            if (btnY) {
                double baseNectarRPM = autoDistanceMode
                        ? turret.calculateRPMFromDistance(DEFAULT_AUTO_DISTANCE_IN, NECTAR_DIST_TABLE, NECTAR_RPM_TABLE)
                        : DEFAULT_MANUAL_NECTAR_RPM;
                targetNectarRPM = Math.max(0.0, Math.min(MAX_FLYWHEEL_RPM, baseNectarRPM + rpmOffset));
            } else if (btnB) {
                targetNectarRPM = MAX_FLYWHEEL_RPM;
            }

            // Convert Target RPMs to Motor Velocities (Ticks per Second)
            double targetPollenVelTicksPerSec = (targetPollenRPM / 60.0) * TICKS_PER_REV;
            double targetNectarVelTicksPerSec = (targetNectarRPM / 60.0) * TICKS_PER_REV;

            if (turret.flyPollen != null) {
                turret.flyPollen.setVelocity(targetPollenVelTicksPerSec);
            }
            if (turret.flyNectar != null) {
                turret.flyNectar.setVelocity(targetNectarVelTicksPerSec);
            }

            // Gamepad 2 Intake & Transfer Motor Controls
            boolean leftBumper = gamepad2.left_bumper || gamepad1.left_bumper;
            boolean rightBumper = gamepad2.right_bumper || gamepad1.right_bumper;
            if (intake.intakeMotor != null) {
                intake.intakeMotor.setPower(leftBumper ? -1.0 : 0.0);
            }
            if (intake.transferMotor != null) {
                intake.transferMotor.setPower(rightBumper ? 1.0 : 0.0);
            }

            if (intake.flowerServos != null) {
                if (gamepad1.left_trigger > 0.1) {
                    intake.flowerServos.setPosition(gamepad1.left_trigger);
                } else if (gamepad1.right_trigger > 0.1) {
                    intake.flowerServos.setPosition(gamepad1.right_trigger);
                } else {
                    intake.flowerServos.setPosition(0.0); // Locked position
                }
            }

            // Motor Velocity / RPM Calculations for Telemetry
            double currentRpmPollen = turret.flyPollen != null ? (turret.flyPollen.getVelocity() / TICKS_PER_REV) * 60.0 : 0.0;
            double currentRpmNectar = turret.flyNectar != null ? (turret.flyNectar.getVelocity() / TICKS_PER_REV) * 60.0 : 0.0;

//            AprilTagClusterDetection clusterDet = cams.getPrimaryClusterDetection();
//            double bearingDeg = Double.NaN;
//            if (TURRET_TRACKING_ENABLED && clusterDet != null && clusterDet.ftcPose != null) {
//                bearingDeg = clusterDet.ftcPose.bearing;
//                long frameNano = clusterDet.frameAcquisitionNanoTime;
//                if (frameNano != lastFrameNano) {                 // only act on a new camera frame
//                    lastFrameNano = frameNano;
//                    if (framesToSkip > 0) {
//                        framesToSkip--;                           // frame was taken while the turret was still moving
//                    } else if (Math.abs(bearingDeg) > TURRET_DEADBAND_DEG
//                            && Math.abs(bearingDeg) <= MAX_VALID_BEARING_DEG) {
//                        double stepDeg = Range.clip(bearingDeg, -MAX_STEP_DEG, MAX_STEP_DEG) / NECTAR_TURRET_PER_SERVO;
//                        nectarPos = Range.clip(nectarPos + TURRET_DIR * TURRET_GAIN * (stepDeg / SERVO_RANGE_DEG),
//                                TURRET_MIN_POS, TURRET_MAX_POS);
//                        setTurretPosition(nectarPos);
//                        framesToSkip = FRAMES_TO_SKIP_AFTER_MOVE;
//                    }
//                }
//            }

            // Telemetry Outputs

//            telemetry.addData("Turret", "Bearing: %.1f | Nectar pos: %.3f | Skip: %d", bearingDeg, nectarPos, framesToSkip);
            telemetry.addData("Heading (Deg)", "%.1f", robotClass.getHeading(AngleUnit.DEGREES));
            telemetry.addData("X value", "%.1f", robotClass.odo.getPosX(DistanceUnit.INCH));
            telemetry.addData("Y value", "%.1f", robotClass.odo.getPosY(DistanceUnit.INCH));
            telemetry.addData("Control Mode (Press X)", autoDistanceMode ? "AUTO (Table @ %.0f in)" : "MANUAL", DEFAULT_AUTO_DISTANCE_IN);
            telemetry.addData("Turret Target (Press Back)", adjustingPollenTurret ? "POLLEN" : "NECTAR");
            telemetry.addData("Flywheel Pollen (A)", "Target: %.0f RPM | Actual: %.0f RPM", targetPollenRPM, currentRpmPollen);
            telemetry.addData("Flywheel Nectar (Y)", "Target: %.0f RPM | Actual: %.0f RPM", targetNectarRPM, currentRpmNectar);
            telemetry.addData("RPM Trim (D-pad)", "%+.0f RPM", rpmOffset);
            telemetry.update();

//            telemetry.addLine("---Camera---");
//            if (clusterDet != null && clusterDet.ftcPose != null) {
//                telemetry.addData("Cluster", clusterDet.metadata != null
//                        ? clusterDet.metadata.name + " " + clusterDet.percentClusterFound + "%"
//                        : "unknown");
//                telemetry.addData("Range / Bearing / Elev", "%.1f in | %.1f deg | %.1f deg",
//                        clusterDet.ftcPose.range, clusterDet.ftcPose.bearing, clusterDet.ftcPose.elevation);
//            } else {
//                telemetry.addLine("No cluster detected");
//            }
//            telemetry.update();


            // turret servos stuff
//            currentDetections = cams.getDetections();
//            if (!currentDetections.isEmpty()) {
//                lastDetections = currentDetections;
//            }

//            telemetry.addLine("---Camera---");
//            if (lastDetections.isEmpty()) {
//                telemetry.addLine("No detections yet");
//            } else {
//                for (AprilTagDetection detection : lastDetections) {
//                    if (detection instanceof AprilTagClusterDetection) {
//                        AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
//                        if (clusterDet.metadata != null) {
//                            telemetry.addLine("Cluster Detected:" + clusterDet.metadata.name + " " + clusterDet.percentClusterFound + "%");
//                            if (clusterDet.ftcPose != null) {
//                                telemetry.addLine("XYZ:" + String.format("%.2f", clusterDet.ftcPose.x) + " " + String.format("%.2f", clusterDet.ftcPose.y) + " " + String.format("%.2f", clusterDet.ftcPose.z));
//                                telemetry.addLine("PRY:" + String.format("%.2f", clusterDet.ftcPose.pitch) + " " + String.format("%.2f", clusterDet.ftcPose.roll) + " " + String.format("%.2f", clusterDet.ftcPose.yaw));
//                                telemetry.addLine("RBE:" + String.format("%.2f", clusterDet.ftcPose.range) + " " + String.format("%.2f", clusterDet.ftcPose.bearing) + " " + String.format("%.2f", clusterDet.ftcPose.elevation));
//                            }
//                            currentServoPosPollen = turret.pollenServos.getPositionLeader(); //later determine the x positions effect on how much the turret needs to turn
//                            currentServoPosNectar = turret.nectarServos.getPositionLeader();
//                            if (-90 < clusterDet.ftcPose.pitch && clusterDet.ftcPose.pitch < 0) { //!!! angle of camera????
//                                telemetry.addLine("pitch part");
//                                if (clusterDet.ftcPose.x > X_DEADBAND) {
//                                    telemetry.addLine("movingjdsfojiweojfe");
//                                    turret.pollenServos.setPosition(Range.clip(currentServoPosPollen+ SERVO_STEP, 0, 1)); //moves right
//                                    turret.nectarServos.setPosition(Range.clip(currentServoPosNectar + SERVO_STEP, 0, 1)); //moves right
//                                } else if (clusterDet.ftcPose.x < -X_DEADBAND) {
//                                    telemetry.addLine("moving");
//                                    turret.pollenServos.setPosition(Range.clip(currentServoPosPollen - SERVO_STEP, 0, 1)); //moves left
//                                    turret.nectarServos.setPosition(Range.clip(currentServoPosNectar - SERVO_STEP, 0, 1)); //moves left
//                                } else {
//                                    telemetry.addLine("centered");
//                                }
//                                telemetry.update();
//                            }
//                        }
//                    }
//                }
//            }
            telemetry.update();
        }   // end of while (opModeIsActive())
    }       // end of runOpMode()

        private void setTurretPosition(double nectarPosition) {
            double scale = NECTAR_TURRET_PER_SERVO / POLLEN_TURRET_PER_SERVO;
            double pollenPos = 0.5 + POLLEN_DIR * scale * (nectarPosition - 0.5) + POLLEN_OFFSET;
            pollenPos = Range.clip(pollenPos, TURRET_MIN_POS, TURRET_MAX_POS);
            if (turret.nectarServos != null) turret.nectarServos.setPosition(nectarPosition);
            if (turret.pollenServos != null) turret.pollenServos.setPosition(pollenPos);
        }
    }           // end of class FixedTDrive
