package org.firstinspires.ftc.teamcode.TeamCode.pedro;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

public class Constants {
    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set("frontLeft");
        c.frontRightName.set("frontRight");
        c.backLeftName.set("backLeft");
        c.backRightName.set("backRight");
        c.frontLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.frontRightDirection.set(DcMotorSimple.Direction.FORWARD);
        c.backLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backRightDirection.set(DcMotorSimple.Direction.FORWARD);
    });
    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
        c.name.set("odo");
        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        c.xPodOffset.set(0.5085615473469411);
        c.yPodOffset.set(-3.3155732642947218);
        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD);
        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD);
        c.globalDistanceUnit.set(DistanceUnit.INCH);
        c.offsetUnits.set(DistanceUnit.INCH);
    });
    public static ForesightConfig foresightConfig = new ForesightConfig(
            c -> {
                Controller primaryTranslationalForward = Controller.proportional(0.4542702810424042);
                Controller secondaryTranslationalForward = Controller.proportional(0.16784073051970413);
                Controller primaryTranslationalLateral = Controller.proportional(0.7342410829457829);
                Controller secondaryTranslationalLateral = Controller.proportional(0.271282460865397);

                c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward).put(2.5, primaryTranslationalForward));
                c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral).put(2.5, primaryTranslationalLateral));

                c.coast.set(Controller.proportionalFeedforward(0.01705121869637993));
                c.brake.set(Controller.proportionalFeedforward(0.01449353589192294));

                c.headingFeedback.set(Controller.proportional(10.993662908500733));
                c.headingBrakeCoefficients.set(Vector2D.cartesian(0.050632477895195295, 0.00817982092971374));

                c.linearBrakeCoefficients.set(Matrix.diag(0.08282750834482398, 0.03665084228720202));
                c.quadraticBrakeCoefficients.set(Matrix.diag(0.0015733359868573998, 0.0024170421631300376));

                c.maxAchievableForwardVelocity.set(57.05690230440041);
                c.maxAchievableStrafeVelocity.set(42.10319609560551);
                c.naturalForwardDeceleration.set(31.213156697547475);
                c.naturalStrafeDeceleration.set(66.62057357923663);
            }
    );
    public static Follower create(HardwareMap h) {
        return new Follower(
                new PinpointLocalizer(h, localizerConfig),
                new Mecanum(h, drivetrainConfig),
                new Foresight(foresightConfig)

        );
    }
}