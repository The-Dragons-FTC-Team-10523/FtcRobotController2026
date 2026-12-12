package org.firstinspires.ftc.teamcode.TeamCode.Teleop.Tests;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Cameras;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.alliance;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;

@TeleOp(name = "TurretCalibration", group = "TeleOp")
public class TurretCalibration extends LinearOpMode {
    @Override
    public void runOpMode() {
        Turret turret = new Turret(hardwareMap);
        Cameras cams = new Cameras(hardwareMap, alliance.RED);
        double nectarPos = 0.5, pollenPos = 0.5;
        boolean pL = false, pR = false, pLB = false, pRB = false;

        if (turret.nectarServos != null) turret.nectarServos.setPosition(nectarPos);
        if (turret.pollenServos != null) turret.pollenServos.setPosition(pollenPos);
        waitForStart();

        while (opModeIsActive()) {
            if (gamepad1.dpad_left && !pL) nectarPos -= 0.05;
            if (gamepad1.dpad_right && !pR) nectarPos += 0.05;
            if (gamepad1.left_bumper && !pLB) pollenPos -= 0.05;
            if (gamepad1.right_bumper && !pRB) pollenPos += 0.05;
            pL = gamepad1.dpad_left; pR = gamepad1.dpad_right;
            pLB = gamepad1.left_bumper; pRB = gamepad1.right_bumper;

            if (turret.nectarServos != null) turret.nectarServos.setPosition(nectarPos);
            if (turret.pollenServos != null) turret.pollenServos.setPosition(pollenPos);

            AprilTagClusterDetection c = cams.getPrimaryClusterDetection();
            telemetry.addData("Nectar", "pos %.2f | servo deg from center: %.1f", nectarPos, (nectarPos - 0.5) * 320.0);
            telemetry.addData("Camera bearing", c != null ? String.format("%.1f deg", c.ftcPose.bearing) : "no cluster");
            telemetry.addData("Pollen", "pos %.2f | servo deg from center: %.1f", pollenPos, (pollenPos - 0.5) * 320.0);
            telemetry.update();
        }
    }
}