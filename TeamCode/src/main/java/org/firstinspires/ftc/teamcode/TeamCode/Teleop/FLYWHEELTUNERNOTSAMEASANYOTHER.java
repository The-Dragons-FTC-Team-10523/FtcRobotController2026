//package org.firstinspires.ftc.teamcode.TeamCode.Teleop;
//import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
//import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//import com.qualcomm.robotcore.hardware.DcMotor;
//
//import com.acmerobotics.dashboard.FtcDashboard;
//import com.acmerobotics.dashboard.config.Config;
//import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
//import com.qualcomm.robotcore.hardware.PIDFCoefficients;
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
//@Config
//@TeleOp(name = "FLYWHEELTUNERNOTSAMEASANYOTHER", group = "TeleOp")
//public class FLYWHEELTUNERNOTSAMEASANYOTHER extends LinearOpMode {
//    public RobotClass robotClass;
//    public Turret turret;
//    public Intake intake;
//    public Cameras cam;
//    public PIDFCoefficients pollenPID;
//    public static double RPM = 4000;
//    final double TICKS_PER_REV = 28.0;
//    public double targetVelocity;
//    List<AprilTagDetection> currentDetections = new ArrayList<>();
//    List<AprilTagDetection> lastDetections = new ArrayList<>();
//    public double range;
//    public double pollenCurrentPosition;
//    public static double kV = 1;
//    public static double kP = 10;
//    public static double kI = 0;
//    public static double kD = 0;
//    public static double kF = 12;
//
//
//
//    @Override
//    public void runOpMode() throws InterruptedException {
//        robotClass = new RobotClass(hardwareMap);
//        turret = new Turret(hardwareMap);
//        intake = new Intake(hardwareMap);
//        cam = new Cameras(hardwareMap, alliance.BLUE);
//        double lastP = Double.NaN, lastI = Double.NaN, lastD = Double.NaN, lastF = Double.NaN;
//
//        turret.flyPollen.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
//        boolean lastUp = false, lastDown = false;
//        double expectedRPM = RPM;
//        int dashEdits = 0;
//        waitForStart();
//
//        Telemetry dashTelemetry= new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
//        while (opModeIsActive()) {
//            if (RPM != expectedRPM) dashEdits++;   // RPM changed by something other than the D-pad
//            if (gamepad1.dpad_up && !lastUp) RPM += 250;
//            if (gamepad1.dpad_down && !lastDown) RPM -= 250;
//            lastUp = gamepad1.dpad_up;
//            expectedRPM = RPM;
//            lastDown = gamepad1.dpad_down;
//            if (kP != lastP || kI != lastI || kD != lastD || kF != lastF) {
//                turret.flyPollen.setVelocityPIDFCoefficients(kP, kI, kD, kF);
//                lastP = kP; lastI = kI; lastD = kD; lastF = kF;
//            }
//            targetVelocity = (RPM / 60.0) * TICKS_PER_REV;
//
//            turret.flyPollen.setVelocity(targetVelocity);
//            intake.intakeMotor.setPower(-1);
//            intake.transferMotor.setPower(1);
//            currentDetections = cam.getDetections();
//            if (!currentDetections.isEmpty()) {
//                lastDetections = currentDetections;
//            }
//
//            telemetry.addLine("---Camera---");
//            if (lastDetections.isEmpty()) {
//                telemetry.addLine("No detections yet");
//            } else {
//                for (AprilTagDetection detection : lastDetections) {
//                    if (detection instanceof AprilTagClusterDetection) {
//                        AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
//                        telemetry.addLine("Cluster Detected:" + clusterDet.metadata.name + " " + clusterDet.percentClusterFound + "%");
//                        if (clusterDet.ftcPose != null) {
//                            if ("RED AUDIENCE".equals(clusterDet.metadata.name) || "RED SCORING".equals(clusterDet.metadata.name)) {
//                                range = clusterDet.ftcPose.range;
//
////                                if (-90 < clusterDet.ftcPose.pitch && clusterDet.ftcPose.pitch < 0) { //!!! angle of camera????
////                                    if (clusterDet.ftcPose.x > .5) {
////                                        pollenCurrentPosition = turret.pollenServos.getPositionLeader();
////                                        turret.pollenServos.setPosition(pollenCurrentPosition + .05);//moves right
////                                    } else if (clusterDet.ftcPose.x < -.5) {
////                                        pollenCurrentPosition = turret.pollenServos.getPositionLeader();
////                                        turret.pollenServos.setPosition(pollenCurrentPosition - .05); //moves left
////                                    } else {
////                                        telemetry.addLine("centered AprilTag");
////                                    }
////                                }
//                            }
//                        }
//                    }
//                }
//            }
//
//            dashTelemetry.addData("Target RPM", RPM);
//            dashTelemetry.addData("Actual RPM", (turret.flyPollen.getVelocity() / TICKS_PER_REV) * 60.0);
//            dashTelemetry.addData("Target Velocity (ticks/s)", targetVelocity);
//            dashTelemetry.addData("Actual Velocity (ticks/s)", turret.flyPollen.getVelocity());
//            dashTelemetry.addData("current kV", kV);
//            dashTelemetry.addData("current kP", kP);
//            dashTelemetry.addData("Mode", turret.flyPollen.getMode());
//            dashTelemetry.addData("Current (A)", turret.flyPollen.getCurrent(org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit.AMPS));
//            dashTelemetry.addData("Dashboard edits received", dashEdits);
//
//            dashTelemetry.update();
//        }
//
//    }
//}
