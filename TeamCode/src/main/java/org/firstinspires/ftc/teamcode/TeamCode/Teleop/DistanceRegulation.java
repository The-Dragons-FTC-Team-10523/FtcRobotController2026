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
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name = "DistanceRegulation", group = "TeleOp")
public class DistanceRegulation extends LinearOpMode {

    public RobotClass robotClass;
    public Turret turret;
    public Cameras cams;
    public Intake intake;
    // Turret aiming (servo)
    static final double SERVO_RANGE_DEG = 320.0;     // full travel over 500-2500us. CHECK YOUR SERVO'S DATASHEET
    static final double TURRET_GAIN = 0.3;           // fraction of the error corrected per update (0-1)
    static final double TURRET_DEADBAND_DEG = 1.0;
    static final double TURRET_DIR = -1.0;            // flip to -1.0 if it turns away from the tag
    static final double TURRET_CENTER = 0.5;
    static final double TURRET_MIN_POS = 0.1;        // soft limits, widen once you know it's safe
    static final double TURRET_MAX_POS = 0.9;
    static final double TURRET_UPDATE_SEC = 0.06;    // don't re-correct on stale camera frames

    private double turretPos = TURRET_CENTER;
    private final ElapsedTime turretTimer = new ElapsedTime();

    double[] wheelSpeeds = {0, 0, 0, 0};
    static final double TICKS_PER_REV = 28.0;
    static final double MAX_TICKS_PER_SEC = 2800.0;

    // Distance Regulation Calibration Constants (Inches & RPM)
    static final double DEFAULT_MANUAL_RPM = 4500.0;
    static final double[] DIST_TABLE = {20, 40, 60, 80, 100, 120};           // inches
    static final double[] RPM_TABLE = {4250, 4250, 4250, 4250, 4250, 4250};
//            {2000, 2800, 3600, 4300, 5000, 5700}; // replace with your measured values
    private double rpmOffset = 0.0;
    private boolean prevDpadUp = false;
    private boolean prevDpadDown = false;
    static final double RPM_STEP = 250.0;
    static final double MAX_FLYWHEEL_RPM = (MAX_TICKS_PER_SEC / TICKS_PER_REV) * 60.0; // 6000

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
            // Toggle Auto-Distance Mode using gamepad1.x
            if (gamepad1.x) {
                autoDistanceMode = !autoDistanceMode;
                sleep(250);
            }

            // Retrieve AprilTag multi-cluster detection
            // D-pad RPM adjustment (rising edge only)
            if (gamepad1.dpad_up && !prevDpadUp) {
                rpmOffset += RPM_STEP;
            }
            if (gamepad1.dpad_down && !prevDpadDown) {
                rpmOffset -= RPM_STEP;
            }
            prevDpadUp = gamepad1.dpad_up;
            prevDpadDown = gamepad1.dpad_down;
            AprilTagClusterDetection clusterDet = cams.getPrimaryClusterDetection();
            double currentDistance = -1.0;
            double bearingDeg = Double.NaN;
            String clusterInfo = "No Cluster";
            float clusterPercent = 0.0f;

            if (clusterDet != null && clusterDet.ftcPose != null) {
                bearingDeg = clusterDet.ftcPose.bearing;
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
                bearingDeg = cams.getTargetBearingDeg();
            }
            if (!Double.isNaN(bearingDeg)
                    && Math.abs(bearingDeg) > TURRET_DEADBAND_DEG
                    && turretTimer.seconds() > TURRET_UPDATE_SEC) {

                // 1:1 gearing means servo degrees = turret degrees
                double deltaPos = TURRET_DIR * TURRET_GAIN * (bearingDeg / SERVO_RANGE_DEG);
                double targetPos = TURRET_CENTER + TURRET_DIR * (bearingDeg / SERVO_RANGE_DEG);
                targetPos = Math.max(TURRET_MIN_POS, Math.min(TURRET_MAX_POS, targetPos));
                turretPos += TURRET_GAIN * (targetPos - turretPos);   // smooth toward the target
                setTurretPosition(turretPos);
                turretTimer.reset();
            }
            double targetRPM = 0.0;




            // Determine Target RPM based on distance regulation and driver controls
            if (gamepad1.a) {
                if (autoDistanceMode && currentDistance > 0) {
                    targetRPM = calculateRPMFromDistance(currentDistance);
                } else if (autoDistanceMode && lastKnownDistance > 0) {
                    targetRPM = calculateRPMFromDistance(lastKnownDistance);
                } else {
                    targetRPM = DEFAULT_MANUAL_RPM;
                }

                // Apply driver trim and keep it within a safe range
                targetRPM = Math.max(0.0, Math.min(MAX_FLYWHEEL_RPM, targetRPM + rpmOffset));
            } else if (gamepad1.b) {
                targetRPM = MAX_FLYWHEEL_RPM;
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
            telemetry.addData("RPM Trim (D-pad)", "%+.0f RPM", rpmOffset);
            telemetry.addData("Turret", "Bearing: %.1f deg | Servo pos: %.3f", bearingDeg, turretPos);
            telemetry.update();
        }
    }
    public double calculateRPMFromDistance(double distanceInches) {
        int last = DIST_TABLE.length - 1;
        if (distanceInches <= DIST_TABLE[0]) return RPM_TABLE[0];
        if (distanceInches >= DIST_TABLE[last]) return RPM_TABLE[last];

        for (int i = 0; i < last; i++) {
            if (distanceInches <= DIST_TABLE[i + 1]) {
                double t = (distanceInches - DIST_TABLE[i]) / (DIST_TABLE[i + 1] - DIST_TABLE[i]);
                return RPM_TABLE[i] + t * (RPM_TABLE[i + 1] - RPM_TABLE[i]);
            }
        }
        return RPM_TABLE[last];
    }
    private void setTurretPosition(double pos) {
        if (turret.pollenServos != null) turret.pollenServos.setPosition(pos);
        if (turret.nectarServos != null) turret.nectarServos.setPosition(pos);
    }

        // Linear interpolation formula:
        // RPM = MIN_RPM + (distance - MIN_DIST) * (MAX_RPM - MIN_RPM) / (MAX_DIST - MIN_DIST)
}
