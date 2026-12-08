package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;

import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;


public class Turret {
    public DcMotorEx flyPollen, flyNectar;
    public Servo pollenServo1, pollenServo2, nectarServo1, nectarServo2;
    public ServoGroup pollenServos, nectarServos;
    public Turret(HardwareMap hardwareMap) {
        flyPollen = hardwareMap.get(DcMotorEx.class, "flyPollen");
        flyNectar = hardwareMap.get(DcMotorEx.class, "flyNectar");
        flyPollen.setDirection(DcMotorSimple.Direction.FORWARD);
        flyNectar.setDirection(DcMotorSimple.Direction.FORWARD);
        pollenServo1 = hardwareMap.get(Servo.class, "pollenServo1");
        pollenServo2 = hardwareMap.get(Servo.class, "pollenServo2");
        nectarServo1 = hardwareMap.get(Servo.class, "nectarServo1");
        nectarServo2 = hardwareMap.get(Servo.class, "nectarServo2");
        pollenServos = new ServoGroup(pollenServo1, pollenServo2);
        nectarServos = new ServoGroup(nectarServo1, nectarServo2);
    }
}