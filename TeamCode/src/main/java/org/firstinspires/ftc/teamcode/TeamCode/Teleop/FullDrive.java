package org.firstinspires.ftc.teamcode.TeamCode.Teleop;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.RobotClass;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;

@TeleOp(name = "FullDrive", group = "TeleOp")
public class FullDrive extends LinearOpMode {

    public RobotClass robotClass;
    public Turret turret;
    public Intake intake;

    double[] wheelSpeeds = {0, 0, 0, 0};
    static final double TICKS_PER_REV = 28.0;

    static final double MAX_TICKS_PER_SEC = 2800.0;

    @Override
    public void runOpMode() {
        // Initialize subsystems

        robotClass = new RobotClass(hardwareMap);
        turret = new Turret(hardwareMap);
        intake = new Intake(hardwareMap);

        turret.nectarServos.setPosition(0.5);
        turret.pollenServos.setPosition(0.5);

        if (turret.flyPollen != null) {
            turret.flyPollen.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            turret.flyPollen.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }
        if (turret.flyNectar != null) {
            turret.flyNectar.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            turret.flyNectar.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }

        telemetry.addData("Status", "FullDrive Initialized. Drive + Shooter + Intake Ready.");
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

            double targetVelA = gamepad1.right_bumper ? MAX_TICKS_PER_SEC : 0.0;
            turret.flyPollen.setVelocity(-targetVelA);


            double targetVelY = gamepad1.left_bumper ? MAX_TICKS_PER_SEC : 0.0;
            turret.flyNectar.setVelocity(-targetVelY);

//            intake.intakeMotor.setPower(gamepad1.left_bumper ? -1.0 : 0.0);
//            intake.transferMotor.setPower(gamepad1.right_bumper ? 1.0 : 0.0);
            if (gamepad1.b) {
                turret.nectarServos.setPosition(0.95);
            } else if (gamepad1.a)
                turret.nectarServos.setPosition(0.05);

            if (gamepad1.y) {
                turret.pollenServos.setPosition(0.95);

            } else if (gamepad1.x) {
                turret.pollenServos.setPosition(0.05);
            }

            double currentRpmA = (turret.flyPollen.getVelocity() / TICKS_PER_REV) * 60.0;
            double currentRpmY = (turret.flyNectar.getVelocity() / TICKS_PER_REV) * 60.0;

            telemetry.addData("Heading (Deg)", "%.1f", robotClass.getHeading(AngleUnit.DEGREES));
            telemetry.addData("FlyWheel 1 (A)", "Target: %.0f RPM | Actual: %.0f RPM", (targetVelA / TICKS_PER_REV) * 60.0, currentRpmA);
            telemetry.addData("FlyWheel 2 (Y)", "Target: %.0f RPM | Actual: %.0f RPM", (targetVelY / TICKS_PER_REV) * 60.0, currentRpmY);
            telemetry.addData("Nectar Servo Pos", "%.3f", turret.nectarServos.getPositionLeader());
            telemetry.addData("Pollen Servo Pos", "%.3f", turret.pollenServos.getPositionLeader());
            telemetry.update();
        }
    }
}
