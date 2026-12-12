//package org.firstinspires.ftc.teamcode.TeamCode.Teleop;
//
//import com.acmerobotics.dashboard.FtcDashboard;
//import com.acmerobotics.dashboard.config.Config;
//import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
//import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
//import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//import com.qualcomm.robotcore.util.Range;
//
//import org.firstinspires.ftc.robotcore.external.Telemetry;
//import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Cameras;
//import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Intake;
//import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.RobotClass;
//import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;
//import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.alliance;
//import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
//import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
//
//import java.util.ArrayList;
//import java.util.List;
//
//@Config
//@TeleOp(name = "FlywheelTuner", group = "TeleOp")
//public class FlywheelTuner extends LinearOpMode {
//
//    // ---------- Editable in FTC Dashboard (public static, not final) ----------
//
//    // Manual flywheel speed, used when USE_DISTANCE_TABLE is false
//    public static double RPM = 2000;
//
//    // Flywheel velocity PIDF (applied to the motor whenever you change them)
//    // Tuning order: set kP/kI/kD to 0, raise kF until Actual RPM ~ Target RPM,
//    // then add kP until it settles quickly. kF ~ 32767 / (max ticks per second).
//    public static double kP = 10;
//    public static double kI = 0;
//    public static double kD = 0;
//    public static double kF = 12;
//
//    public static double kV = 1; // not used by the code yet
//
//    // Distance (camera range) -> RPM table. Keep distances in ascending order.
//    public static boolean USE_DISTANCE_TABLE = false;
//    public static double DIST_1 = 24, RPM_1 = 1800;
//    public static double DIST_2 = 48, RPM_2 = 2000;
//    public static double DIST_3 = 72, RPM_3 = 2300;
//
//    // AprilTag aiming
//    public static double SERVO_STEP = 0.05;  // servo change per loop
//    public static double X_DEADBAND = 0.5;   // how close to centered counts as "centered"
//
//    // ---------- Your original fields ----------
//
//    public RobotClass robotClass;
//    public Turret turret;
//    public Intake intake;
//    public Cameras cam;
//    static final double TICKS_PER_REV = 28.0;
//    public double targetVelocity;
//    List<AprilTagDetection> currentDetections = new ArrayList<>();
//    List<AprilTagDetection> lastDetections = new ArrayList<>();
//    public double range;
//    public double pollenCurrentPosition;
//
//    @Override
//    public void runOpMode() throws InterruptedException {
//        robotClass = new RobotClass(hardwareMap);
//        turret = new Turret(hardwareMap);
//        intake = new Intake(hardwareMap);
//        cam = new Cameras(hardwareMap, alliance.BLUE);
//
//        // Sends telemetry to both the Driver Station and the Dashboard graph
//        Telemetry dashTelemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
//
//        // NaN forces the PIDF to be applied on the first loop
//        double lastP = Double.NaN, lastI = Double.NaN, lastD = Double.NaN, lastF = Double.NaN;
//
//        waitForStart();
//        while (opModeIsActive()) {
//
//            // Push PIDF to the motor only when a value changed on the Dashboard
//            if (kP != lastP || kI != lastI || kD != lastD || kF != lastF) {
//                turret.flyPollen.setVelocityPIDFCoefficients(kP, kI, kD, kF);
//                lastP = kP;
//                lastI = kI;
//                lastD = kD;
//                lastF = kF;
//            }
//
//            // Pick the target RPM (uses range from the previous loop's camera reading)
//            double desiredRPM = RPM;
//            if (USE_DISTANCE_TABLE && range > 0) {
//                desiredRPM = rpmFromRange(range);
//            }
//            targetVelocity = (desiredRPM / 60.0) * TICKS_PER_REV;
//            turret.flyPollen.setVelocity(targetVelocity);
//
//            currentDetections = cam.getDetections();
//            if (!currentDetections.isEmpty()) {
//                lastDetections = currentDetections;
//            }
//
//            dashTelemetry.addLine("---Camera---");
//            if (lastDetections.isEmpty()) {
//                dashTelemetry.addLine("No detections yet");
//            } else {
//                for (AprilTagDetection detection : lastDetections) {
//                    if (detection instanceof AprilTagClusterDetection) {
//                        AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
//                        dashTelemetry.addLine("Cluster Detected:" + clusterDet.metadata.name + " " + clusterDet.percentClusterFound + "%");
//                        if (clusterDet.ftcPose != null) {
//                            if ("RED AUDIENCE".equals(clusterDet.metadata.name) || "RED SCORING".equals(clusterDet.metadata.name)) {
//                                range = clusterDet.ftcPose.range;
//                                if (-90 < clusterDet.ftcPose.pitch && clusterDet.ftcPose.pitch < 0) { //!!! angle of camera????
//                                    if (clusterDet.ftcPose.x > X_DEADBAND) {
//                                        pollenCurrentPosition = turret.pollenServos.getPositionLeader();
//                                        turret.pollenServos.setPosition(Range.clip(pollenCurrentPosition + SERVO_STEP, 0, 1)); //moves right
//                                    } else if (clusterDet.ftcPose.x < -X_DEADBAND) {
//                                        pollenCurrentPosition = turret.pollenServos.getPositionLeader();
//                                        turret.pollenServos.setPosition(Range.clip(pollenCurrentPosition - SERVO_STEP, 0, 1)); //moves left
//                                    } else {
//                                        dashTelemetry.addLine("centered AprilTag");
//                                    }
//                                }
//                            }
//                        }
//                    }
//                }
//            }
//
//            double actualVelocity = turret.flyPollen.getVelocity();
//            double actualRPM = (actualVelocity / TICKS_PER_REV) * 60.0;
//
//            // Target and Actual in the same units so they overlay on the Dashboard graph
//            dashTelemetry.addData("Target RPM", desiredRPM);
//            dashTelemetry.addData("Actual RPM", actualRPM);
//            dashTelemetry.addData("Target Velocity (ticks/s)", targetVelocity);
//            dashTelemetry.addData("Actual Velocity (ticks/s)", actualVelocity);
//            dashTelemetry.addData("range", String.format("%.2f", range));
//
//            dashTelemetry.addData("current kV", kV);
//            dashTelemetry.addData("current kP", kP);
//            dashTelemetry.addData("flywheel kP", kP);
//            dashTelemetry.addData("flywheel kF", kF);
//
//            dashTelemetry.update();
//        }
//    }
//
//    // Linear interpolation between the three table points
//    private double rpmFromRange(double d) {
//        if (d <= DIST_1) return RPM_1;
//        if (d >= DIST_3) return RPM_3;
//        if (d <= DIST_2) return lerp(d, DIST_1, DIST_2, RPM_1, RPM_2);
//        return lerp(d, DIST_2, DIST_3, RPM_2, RPM_3);
//    }
//
//    private double lerp(double x, double x0, double x1, double y0, double y1) {
//        return y0 + (x - x0) * (y1 - y0) / (x1 - x0);
//    }
//}