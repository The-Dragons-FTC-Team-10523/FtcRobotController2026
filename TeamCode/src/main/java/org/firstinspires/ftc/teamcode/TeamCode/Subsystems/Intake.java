package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.ServoImplEx;


public class Intake {
    public DcMotorEx intakeMotor, transferMotor;
    public ServoImplEx pollenWall, nectarWall, flowerServo1, flowerServo2;
    public ServoGroup flowerServos;
    public Intake(HardwareMap hardwareMap) {
        intakeMotor = hardwareMap.tryGet(DcMotorEx.class, "intakeMotor");
        transferMotor = hardwareMap.tryGet(DcMotorEx.class, "transferMotor");
        if (intakeMotor != null) intakeMotor.setDirection(DcMotorEx.Direction.FORWARD);
        if (transferMotor != null) transferMotor.setDirection(DcMotorEx.Direction.FORWARD);
        pollenWall = hardwareMap.tryGet(ServoImplEx.class, "pollenWall");
        nectarWall = hardwareMap.tryGet(ServoImplEx.class, "nectarWall");
        flowerServo1 = hardwareMap.tryGet(ServoImplEx.class, "flowerServo1");
        flowerServo2 = hardwareMap.tryGet(ServoImplEx.class, "flowerServo2");
        flowerServo1.setDirection(Servo.Direction.REVERSE);
        flowerServos = new ServoGroup(flowerServo1, flowerServo2);
    }
}