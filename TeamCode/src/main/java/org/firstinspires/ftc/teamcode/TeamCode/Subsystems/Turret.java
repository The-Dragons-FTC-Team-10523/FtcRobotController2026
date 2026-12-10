package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;


public class Turret {
    public DcMotorEx flyPollen, flyNectar;
    public Servo pollenServo1, pollenServo2;
    public Servo nectarServo1, nectarServo2;
    public ServoGroup pollenServos, nectarServos;
    public PIDFCoefficients pollenPID, nectarPID;
    public Turret(HardwareMap hardwareMap) {
        pollenPID = new PIDFCoefficients(1, 1, 1, 1);
        nectarPID = new PIDFCoefficients(1, 1, 1, 1);
        flyPollen = hardwareMap.tryGet(DcMotorEx.class, "flyPollen");
        flyNectar = hardwareMap.tryGet(DcMotorEx.class, "flyNectar");
        if (flyPollen != null) flyPollen.setDirection(DcMotorSimple.Direction.FORWARD);
        if (flyNectar != null) flyNectar.setDirection(DcMotorSimple.Direction.FORWARD);
        pollenServo1 = hardwareMap.tryGet(Servo.class, "pollenServo1");
        pollenServo2 = hardwareMap.tryGet(Servo.class, "pollenServo2");
        nectarServo1 = hardwareMap.tryGet(Servo.class, "nectarServo1");
        nectarServo2 = hardwareMap.tryGet(Servo.class, "nectarServo2");
        pollenServos = new ServoGroup(pollenServo1, pollenServo2);
        nectarServos = new ServoGroup(nectarServo1, nectarServo2);


        pollenServos.setPwmRange(500, 2500);
        nectarServos.setPwmRange(500, 2500);
    }
}