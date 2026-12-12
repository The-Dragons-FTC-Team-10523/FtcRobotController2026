package org.firstinspires.ftc.teamcode.TeamCode.Auto;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.RobotClass;
import org.firstinspires.ftc.teamcode.TeamCode.Subsystems.Turret;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;
import static com.pedropathing.api.Paths.*;
import com.pedropathing.paths.Path;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;

import static com.pedropathing.ivy.Command.build;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.pedropathing.follower.Follower;
import org.firstinspires.ftc.teamcode.TeamCode.pedro.Constants;

@Autonomous(name = "BasicAuto", group = "Autonomous")
public class BasicAuto extends OpMode {
    private Follower follower;
    public static Turret turret;
    public static Intake intake;
    private final PoseFactory p = PoseFactory.degrees();
    static ElapsedTime waitTimer= new ElapsedTime();
    public double stopTime;
    private final Pose startPose = p.of(0.5, -1, -0.1);
    private final Pose secondPose = p.of(-0.2, -29.9, -2.3);
    private final Pose thirdPose = p.of(40.1, -29.9, -2.4);
    private final Pose fourthPose = p.of(56.3, -79.5, -178.6);
    public static ElapsedTime flywheelTimer= new ElapsedTime();


    private Path firstPath() {
        return line(startPose, secondPose).linear(startPose, secondPose);
    }
    private Path secondPath() {
        return line(secondPose, thirdPose).linear(secondPose, thirdPose);
    }
    private Path thirdPath() {
        return line(thirdPose, fourthPose).linear(thirdPose, fourthPose);
    }

    public static Command wait(int seconds){
        return Command.build()
                .setStart(() -> waitTimer.reset())
                .setDone(() -> waitTimer.seconds() >= seconds);
    }
    public static Command startShoot() {
        return Command.build()
                .setExecute(() -> turret.pollenShoot())
                .setDone(() -> true);

    }
    public static Command shootPollen(double time) {
        return Command.build()
                .setExecute(() -> flywheelTimer.startTime())
                .setExecute(() -> intake.transferMotor.setPower(1) )
                .setExecute(() -> intake.intakeMotor.setPower(1))
                .setDone(() -> flywheelTimer.seconds() >= time)
                .setEnd(endCondition -> turret.flyPollen.setVelocity(0))
                .setEnd(endCondition -> intake.transferMotor.setPower(0))
                .setEnd(endCondition -> intake.intakeMotor.setPower(0))
                .requiring(turret.flyPollen, intake.transferMotor, intake.intakeMotor);
    }
    private Command basicAuto() {
        return sequential(
                startShoot(),
                wait(2),
                shootPollen(3),
                wait(2),
                follow(follower, firstPath()),
                follow(follower, secondPath()),
                follow(follower, thirdPath())
        );
    }
    @Override
    public void init() {
        Scheduler.reset();
        turret = new Turret(hardwareMap);
        intake = new Intake(hardwareMap);
        follower = Constants.create(hardwareMap);
        follower.setPose(startPose);
        follower.update();

    }
    @Override
    public void start() {

        schedule(basicAuto());
    }

    @Override
    public void loop() {
        follower.update();
        Scheduler.execute();


        telemetry.addData("X", follower.pose().x());
        telemetry.addData("Y", follower.pose().y());
        telemetry.addData("Heading", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("Follower Mode", follower.mode());
        telemetry.update();
    }


}