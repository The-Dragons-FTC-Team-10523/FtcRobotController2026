package org.firstinspires.ftc.teamcode.TeamCode.Teleop.Tests;

import java.util.Locale;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//documentation (from store page) FOR DRIVETRAIN
@TeleOp(name="odo", group="Linear Opmode")
public class odo extends LinearOpMode {
    GoBildaPinpointDriver odo;  // Declare OpMode member for the Odometry Computer
    double SWYFT_ENCODER_RESOLUTION = 34.31; //4096PPR/(38mm Diameter*3.1415)
    @Override
    public void runOpMode() {

        // Initialize hardware
        odo = hardwareMap.get(GoBildaPinpointDriver.class, "odo"); // initialize the Odometry Computer

        odo.setOffsets(16, 36,DistanceUnit.MM);  // These should be tuned for each robot, x is the forward/backward
        // and offset from the computer and the y is strafe and is from either the middle or front of the robot

        odo.setEncoderResolution(SWYFT_ENCODER_RESOLUTION, DistanceUnit.MM);
        // Encoder resolution for SWYFT Odometry pods
        odo.setEncoderDirections(GoBildaPinpointDriver.EncoderDirection.FORWARD,GoBildaPinpointDriver.EncoderDirection.FORWARD);
        // Direction of encoder if encoder value is flipped change here(first is for x and second is for y)

        //odo.recalibrateIMU(); // used if only to recalibrate IMU not to reset position
        odo.resetPosAndIMU(); // resets the position back to 0,0,0 and recalibrates the IMU

        telemetry.addData("Status", "Initialized");
        telemetry.addData("X offset", odo.getXOffset(DistanceUnit.MM));
        telemetry.addData("Y offset", odo.getYOffset(DistanceUnit.MM));
        telemetry.addData("Device Version Number:", odo.getDeviceVersion());
        telemetry.addData("Heading Scalar", odo.getYawScalar());
        telemetry.update();


        waitForStart();
        while (opModeIsActive()) {

            odo.update(); // Updates the odometry
            Pose2D pos = odo.getPosition();
            String data = String.format(Locale.US, "{X: %.3f, Y: %.3f, H: %.3f}", pos.getX(DistanceUnit.MM), pos.getY(DistanceUnit.MM), pos.getHeading(AngleUnit.DEGREES));

            if (gamepad1.a){
                odo.resetPosAndIMU(); //resets the position to 0 and recalibrates the IMU
            }

            if (gamepad1.b){
                odo.recalibrateIMU(); //recalibrates the IMU without resetting position
            }

            telemetry.addData("Status", odo.getDeviceStatus()); // Prints the device status

            telemetry.addData("Pinpoint Frequency", odo.getFrequency()); //prints/gets the current refresh rate of the Pinpoint

            telemetry.addData("odo data", data); // prints the heading, x value, and y value

            telemetry.update(); // updates telemetry
        }
    }
// the documentation- https://javadoc.io/doc/org.firstinspires.ftc/Hardware/latest/com/qualcomm/hardware/gobilda/GoBildaPinpointDriver.html
}
