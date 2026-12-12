package org.firstinspires.ftc.teamcode.TeamCode.Teleop.Tests;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.ServoImplEx;
import com.qualcomm.robotcore.util.ElapsedTime;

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

    // Turret aiming (servo)
    static final double SERVO_RANGE_DEG = 320.0;
    static final double TURRET_GAIN = 0.8;              // fine to be high now that frames are fresh
    static final double TURRET_DEADBAND_DEG = 2.0;
    static final double TURRET_DIR = -1.0;
    static final double TURRET_CENTER = 0.5;
    static final double TURRET_MAX_TRAVEL_DEG = 90.0;   // +/- from center. Set to what your cords allow
    static final double TURRET_MIN_POS = TURRET_CENTER - TURRET_MAX_TRAVEL_DEG / SERVO_RANGE_DEG;
    static final double TURRET_MAX_POS = TURRET_CENTER + TURRET_MAX_TRAVEL_DEG / SERVO_RANGE_DEG;
    static final double MAX_VALID_BEARING_DEG = 45.0;   // a webcam can't see farther off-axis than this, so bigger = bad pose
    static final double MAX_STEP_DEG = 20.0;            // never move more than this per correction
    static final int FRAMES_TO_SKIP_AFTER_MOVE = 2;     // raise if it still overshoots

    // Pollen turret mimics nectar
    static final double POLLEN_DIR = -1.0;               // -1.0 if pollen is mounted mirrored
    static final double POLLEN_OFFSET = 0.0;
    // Turret degrees of rotation per servo degree (from the calibration OpMode or tooth count)
    static final double NECTAR_TURRET_PER_SERVO = 1.0;
    static final double POLLEN_TURRET_PER_SERVO = 1.0;

    static final double POLLEN_MIN_POS = 0.1;   // pollen's own cord limits, since it now moves by a different amount
    static final double POLLEN_MAX_POS = 0.9;// servo position trim (0.01 is about 3.2 deg)

    private double turretPos = TURRET_CENTER;
    private long lastFrameNano = 0;
    private int framesToSkip = 0;
    private double desiredTurretPos = TURRET_CENTER;
    private final ElapsedTime turretTimer = new ElapsedTime();

    double[] wheelSpeeds = {0, 0, 0, 0};
    static final double TICKS_PER_REV = 28.0;
    static final double MAX_TICKS_PER_SEC = 2800.0;

    // Separate Distance Regulation Tables (Inches & RPM) for Pollen and Nectar
    static final double DEFAULT_MANUAL_POLLEN_RPM = 4500.0;
    static final double[] POLLEN_DIST_TABLE = {20, 40, 60, 80, 100, 120};              // inches
    static final double[] POLLEN_RPM_TABLE  = {4250, 4250, 4250, 4250, 4250, 4250};    // replace with measured values

    static final double DEFAULT_MANUAL_NECTAR_RPM = 4500.0;
    static final double[] NECTAR_DIST_TABLE = {20, 40, 60, 80, 100, 120};              // inches
    static final double[] NECTAR_RPM_TABLE  = {4000, 4000, 4000, 4000, 4000, 4000};
    // replace with measured values

    private double rpmOffset = 0.0;
    private boolean prevDpadUp = false;
    private boolean prevDpadDown = false;
    private boolean prevX = false;
    static final double RPM_STEP = 250.0;
    static final double MAX_FLYWHEEL_RPM = (MAX_TICKS_PER_SEC / TICKS_PER_REV) * 60.0; // 6000

    private boolean autoDistanceMode = true;
    private double lastKnownDistance = -1.0;

    @Override
    public void runOpMode() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        robotClass = new RobotClass(hardwareMap);
        turret = new Turret(hardwareMap);
        intake = new Intake(hardwareMap);
        cams = new Cameras(hardwareMap, alliance.BLUE);

        // Set to your exact cluster name once verified in telemetry; leave null to track any cluster.
        cams.setTargetCluster(null);

        // CRITICAL FLYWHEEL SAFETY & VELOCITY PIDF CONFIGURATION: Use FLOAT, REVERSE direction & tuned PIDF
        if (turret.flyPollen != null) {
            turret.flyPollen.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            turret.flyPollen.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            turret.flyPollen.setDirection(DcMotorSimple.Direction.REVERSE);
            turret.flyPollen.setVelocityPIDFCoefficients(10.0, 0.0, 0.0, 12.0);
        }
        if (turret.flyNectar != null) {
            turret.flyNectar.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            turret.flyNectar.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            turret.flyNectar.setDirection(DcMotorSimple.Direction.REVERSE);
            turret.flyNectar.setVelocityPIDFCoefficients(10.0, 0.0, 0.0, 12.0);
        }

        telemetry.addData("Status", "Dual Flywheels, Intake & AprilTag Multi-Cluster Camera Ready.");
        telemetry.update();

        setTurretPosition(turretPos);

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

            // Toggle Auto-Distance Mode using gamepad1.x (non-blocking)
            if (gamepad1.x && !prevX) {
                autoDistanceMode = !autoDistanceMode;
            }
            prevX = gamepad1.x;

            // D-pad RPM adjustment (rising edge only)
            if (gamepad1.dpad_up && !prevDpadUp) {
                rpmOffset += RPM_STEP;
            }
            if (gamepad1.dpad_down && !prevDpadDown) {
                rpmOffset -= RPM_STEP;
            }
            prevDpadUp = gamepad1.dpad_up;
            prevDpadDown = gamepad1.dpad_down;

            // Retrieve AprilTag cluster center detection
            AprilTagClusterDetection clusterDet = cams.getPrimaryClusterDetection();
            double currentDistance = -1.0;
            double bearingDeg = Double.NaN;
            String clusterInfo = cams.getTargetCluster() != null
                    ? "Target (" + cams.getTargetCluster() + ") Not Found"
                    : "No Cluster";
            float clusterPercent = 0.0f;
            boolean hasClusterCenter = false;


            if (clusterDet != null && clusterDet.ftcPose != null) {
                bearingDeg = clusterDet.ftcPose.bearing;
                currentDistance = clusterDet.ftcPose.range;
                lastKnownDistance = currentDistance;
                clusterPercent = clusterDet.percentClusterFound;
                hasClusterCenter = true;
                if (clusterDet.metadata != null) {
                    clusterInfo = clusterDet.metadata.name;
                }
            } else if (cams.getTargetCluster() == null) {
                currentDistance = cams.getTargetDistanceInches();
                if (currentDistance > 0) {
                    lastKnownDistance = currentDistance;
                }
                bearingDeg = cams.getTargetBearingDeg();
            }

            // Closed-loop aiming when target bearing is detected (and auto distance mode is enabled), or manual D-pad Left/Right control
            boolean hasValidBearing = !Double.isNaN(bearingDeg);
            if (hasValidBearing && autoDistanceMode) {
                long frameNano = (clusterDet != null) ? clusterDet.frameAcquisitionNanoTime : System.nanoTime();

                if (frameNano != lastFrameNano) {            // only act on a NEW camera frame
                    lastFrameNano = frameNano;

                    if (framesToSkip > 0) {
                        framesToSkip--;                      // this frame was taken while the turret was still moving
                    } else if (Math.abs(bearingDeg) > TURRET_DEADBAND_DEG  && Math.abs(bearingDeg) <= MAX_VALID_BEARING_DEG) {
                        double stepDeg = Math.max(-MAX_STEP_DEG, Math.min(MAX_STEP_DEG, bearingDeg));
                        double servoStepDeg = stepDeg / NECTAR_TURRET_PER_SERVO;
                        double nextPos = turretPos + TURRET_DIR * TURRET_GAIN * (servoStepDeg / SERVO_RANGE_DEG);
                        turretPos = Math.max(TURRET_MIN_POS, Math.min(TURRET_MAX_POS, nextPos));
                        desiredTurretPos = turretPos;
                        setTurretPosition(turretPos);
                        framesToSkip = FRAMES_TO_SKIP_AFTER_MOVE;

                    }
                }
            } else {
                // Manual Turret Rotation: D-pad Left rotates Left, D-pad Right rotates Right
                if (gamepad1.dpad_left) {
                    turretPos = Math.max(TURRET_MIN_POS, turretPos - 0.005);
                    desiredTurretPos = turretPos;
                    setTurretPosition(turretPos);
                } else if (gamepad1.dpad_right) {
                    turretPos = Math.min(TURRET_MAX_POS, turretPos + 0.005);
                    desiredTurretPos = turretPos;
                    setTurretPosition(turretPos);
                }
            }

            double effectiveDistance = -1.0;
            if (autoDistanceMode) {
                if (currentDistance > 0) {
                    effectiveDistance = currentDistance;
                } else if (lastKnownDistance > 0) {
                    effectiveDistance = lastKnownDistance;
                }
            }

            // Determine Target RPMs for Pollen (gamepad1.a / b) and Nectar (gamepad1.y / b)
            double targetPollenRPM = 0.0;
            if (gamepad1.a) {
                double basePollenRPM = (effectiveDistance > 0)
                        ? calculateRPMFromDistance(effectiveDistance, POLLEN_DIST_TABLE, POLLEN_RPM_TABLE)
                        : DEFAULT_MANUAL_POLLEN_RPM;
                targetPollenRPM = Math.max(0.0, Math.min(MAX_FLYWHEEL_RPM, basePollenRPM + rpmOffset));
            } else if (gamepad1.b) {
                targetPollenRPM = MAX_FLYWHEEL_RPM;
            }

            double targetNectarRPM = 0.0;
            if (gamepad1.y) {
                double baseNectarRPM = (effectiveDistance > 0)
                        ? calculateRPMFromDistance(effectiveDistance, NECTAR_DIST_TABLE, NECTAR_RPM_TABLE)
                        : DEFAULT_MANUAL_NECTAR_RPM;
                targetNectarRPM = Math.max(0.0, Math.min(MAX_FLYWHEEL_RPM, baseNectarRPM + rpmOffset));
            } else if (gamepad1.b) {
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

            // Telemetry Outputs (sent to both Driver Station and FTC Dashboard)
            telemetry.addData("Heading (Deg)", "%.1f", robotClass.getHeading(AngleUnit.DEGREES));
            telemetry.addData("Control Mode (Press X to Toggle)", autoDistanceMode ? "AUTO (Cluster Regulated)" : "MANUAL");
            telemetry.addData("Nectar Servos Hardware", "S1: %s | S2: %s | Pos: %.3f",
                    turret.nectarServo1 != null ? "OK" : "MISSING",
                    turret.nectarServo2 != null ? "OK" : "MISSING",
                    turretPos);
            telemetry.addData("Pollen Servos Hardware", "S1: %s | S2: %s",
                    turret.pollenServo1 != null ? "OK" : "MISSING",
                    turret.pollenServo2 != null ? "OK" : "MISSING");
            if (currentDistance > 0) {
                telemetry.addData("AprilTag Cluster", "%s (Found: %.0f%%) | Range: %.1f in", clusterInfo, clusterPercent, currentDistance);
            } else if (lastKnownDistance > 0) {
                telemetry.addData("AprilTag Cluster", "LOST (Last Range: %.1f in)", lastKnownDistance);
            } else {
                telemetry.addData("AprilTag Cluster", "NO CLUSTER DETECTED");
            }

            telemetry.addData("Turret", "Bearing: %.1f deg | Pos: %.3f | Skip: %d", bearingDeg, turretPos, framesToSkip);
            if (hasClusterCenter) {
                telemetry.addData("Frame age (ms)", "%.0f", (System.nanoTime() - clusterDet.frameAcquisitionNanoTime) / 1e6);
            }
            telemetry.addData("Flywheel Pollen (A Pressed: " + gamepad1.a + ")", "Target: %.0f RPM | Actual: %.0f RPM", targetPollenRPM, currentRpmPollen);
            telemetry.addData("Flywheel Nectar (Y Pressed: " + gamepad1.y + ")", "Target: %.0f RPM | Actual: %.0f RPM", targetNectarRPM, currentRpmNectar);
            telemetry.addData("RPM Trim (D-pad)", "%+.0f RPM", rpmOffset);
            telemetry.addData("Turret", "Bearing: %.1f deg | Desired: %.3f | ActualPos: %.3f",
                    bearingDeg, desiredTurretPos, turretPos);
            if (turret.nectarServo1 instanceof ServoImplEx) {
                ServoImplEx ex = (ServoImplEx) turret.nectarServo1;
                PwmControl.PwmRange range = ex.getPwmRange();
                telemetry.addData(
                        "NectarS1 PWM",
                        "%.1f / %.1f us | Enabled=%s",
                        range.usPulseLower,
                        range.usPulseUpper,
                        ex.isPwmEnabled()
                );
            }
            telemetry.update();
        }
    }

    public double calculateRPMFromDistance(double distanceInches, double[] distTable, double[] rpmTable) {
        int last = Math.min(distTable.length, rpmTable.length) - 1;
        if (last < 0) return 0.0;
        if (distanceInches <= distTable[0]) return rpmTable[0];
        if (distanceInches >= distTable[last]) return rpmTable[last];

        for (int i = 0; i < last; i++) {
            if (distanceInches <= distTable[i + 1]) {
                double t = (distanceInches - distTable[i]) / (distTable[i + 1] - distTable[i]);
                return rpmTable[i] + t * (rpmTable[i + 1] - rpmTable[i]);
            }
        }
        return rpmTable[last];
    }

    private void setTurretPosition(double nectarPos) {
        double scale = NECTAR_TURRET_PER_SERVO / POLLEN_TURRET_PER_SERVO;
        double pollenPos = TURRET_CENTER + POLLEN_DIR * scale * (nectarPos - TURRET_CENTER) + POLLEN_OFFSET;
        pollenPos = Math.max(POLLEN_MIN_POS, Math.min(POLLEN_MAX_POS, pollenPos));
        if (turret.nectarServos != null) turret.nectarServos.setPosition(nectarPos);
        if (turret.pollenServos != null) turret.pollenServos.setPosition(pollenPos);
    }
    // Linear interpolation formula:
    // RPM = MIN_RPM + (distance - MIN_DIST) * (MAX_RPM - MIN_RPM) / (MAX_DIST - MIN_DIST)
}