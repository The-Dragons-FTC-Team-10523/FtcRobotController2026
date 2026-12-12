package org.firstinspires.ftc.teamcode.TeamCode.Teleop.Tests;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Servo;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;

@TeleOp(name = "ServoModeTest", group = "TeleOp")
public class ServoModeTest extends LinearOpMode {
    // 0 = nectarServo1, 1 = nectarServo2, 2 = pollenServo1, 3 = pollenServo2
    static final int TEST_SERVO = 0;

    @Override
    public void runOpMode() {
        Turret turret = new Turret(hardwareMap);
        Servo[] servos = {turret.nectarServo1, turret.nectarServo2, turret.pollenServo1, turret.pollenServo2};
        String[] names = {"nectarServo1", "nectarServo2", "pollenServo1", "pollenServo2"};
        Servo s = servos[TEST_SERVO];

        double pos = 0.5;
        boolean pUp = false, pDown = false;
        waitForStart();
        if (s != null) s.setPosition(pos);

        while (opModeIsActive()) {
            if (gamepad1.dpad_up && !pUp) pos = Math.min(0.7, pos + 0.02);
            if (gamepad1.dpad_down && !pDown) pos = Math.max(0.3, pos - 0.02);
            pUp = gamepad1.dpad_up;
            pDown = gamepad1.dpad_down;

            if (s != null) s.setPosition(pos);
            telemetry.addData("Servo", names[TEST_SERVO] + (s == null ? " (NOT FOUND)" : ""));
            telemetry.addData("Position", "%.2f", pos);
            telemetry.update();
        }
    }
}