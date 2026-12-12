package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;


import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.ServoImplEx;
import com.qualcomm.robotcore.util.ElapsedTime;


public class Turret {
    public DcMotorEx flyPollen, flyNectar;
    public ServoImplEx pollenServo1, pollenServo2;
    public ServoImplEx nectarServo1, nectarServo2;
    public ServoGroup pollenServos, nectarServos;
    static final double TURRET_MIN_POS = 0.05;
    static final double TURRET_MAX_POS = 0.95;
    static final double TURRET_STEP = 0.004;

    private boolean adjustingPollenTurret = false; // false = Nectar, true = Pollen
    private boolean prevBack = false;

    double[] wheelSpeeds = {0, 0, 0, 0};
    static final double TICKS_PER_REV = 28.0;
    static final double MAX_TICKS_PER_SEC = 2800.0;

    // Separate Distance Regulation Tables (Inches & RPM) for Pollen and Nectar
    static final double DEFAULT_MANUAL_POLLEN_RPM = 4500.0;
    static final double[] POLLEN_DIST_TABLE = {20, 40, 60, 80, 100, 120};              // inches
    static final double[] POLLEN_RPM_TABLE  = {4250, 4250, 4250, 4250, 4250, 4250};    // replace with measured values

    static final double DEFAULT_MANUAL_NECTAR_RPM = 4500.0;
    static final double[] NECTAR_DIST_TABLE = {20, 40, 60, 80, 100, 120};              // inches
    static final double[] NECTAR_RPM_TABLE  = {4000, 4000, 4000, 4000, 4000, 4000};    // replace with measured values

    // Fallback distance (inches) used in auto-distance mode
    static final double DEFAULT_AUTO_DISTANCE_IN = 60.0;

    private double rpmOffset = 0.0;
    static final double RPM_STEP = 250.0;
    double targetPollenRPM;
    static final double MAX_FLYWHEEL_RPM = (MAX_TICKS_PER_SEC / TICKS_PER_REV) * 60.0; // 6000


    private boolean autoDistanceMode = true;
    public PIDFCoefficients  nectarPID;
    public Turret(HardwareMap hardwareMap){

        flyPollen = hardwareMap.tryGet(DcMotorEx.class, "flyPollen");
        flyNectar = hardwareMap.tryGet(DcMotorEx.class, "flyNectar");
        if (flyPollen != null) flyPollen.setDirection(DcMotorSimple.Direction.FORWARD);
        if (flyNectar != null) flyNectar.setDirection(DcMotorSimple.Direction.FORWARD);
        pollenServo1 = hardwareMap.tryGet(ServoImplEx.class, "pollenServo1");
        pollenServo2 = hardwareMap.tryGet(ServoImplEx.class, "pollenServo2");
        nectarServo1 = hardwareMap.tryGet(ServoImplEx.class, "nectarServo1");
        nectarServo2 = hardwareMap.tryGet(ServoImplEx.class, "nectarServo2");
        pollenServos = new ServoGroup(pollenServo1, pollenServo2);
        nectarServos = new ServoGroup(nectarServo1, nectarServo2);


        pollenServos.setPwmRange(500, 2500);
        nectarServos.setPwmRange(500, 2500);
    }
    public void initiateFlywheels() {
        if (flyPollen != null) {
            flyPollen.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            flyPollen.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            flyPollen.setDirection(DcMotorSimple.Direction.REVERSE);
            flyPollen.setVelocityPIDFCoefficients(10.0, 0.0, 0.0, 12.0);
        }
        if (flyNectar != null) {
            flyNectar.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            flyNectar.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            flyNectar.setDirection(DcMotorSimple.Direction.REVERSE);
            flyNectar.setVelocityPIDFCoefficients(10.0, 0.0, 0.0, 12.0);
        }
    }
    public void pollenShoot(){
        double basePollenRPM = autoDistanceMode
                ? calculateRPMFromDistance(DEFAULT_AUTO_DISTANCE_IN, POLLEN_DIST_TABLE, POLLEN_RPM_TABLE)
                : DEFAULT_MANUAL_POLLEN_RPM;
        targetPollenRPM = Math.max(0.0, Math.min(MAX_FLYWHEEL_RPM, basePollenRPM + rpmOffset));
        double targetPollenVelTicksPerSec = (targetPollenRPM / 60.0) * TICKS_PER_REV;
        flyPollen.setVelocity(targetPollenVelTicksPerSec);
    }
    public double calculateRPMFromDistance(double distanceInches, double[] distTable, double[] rpmTable) {
        int last = Math.min(distTable.length, rpmTable.length) - 1;
        if (last < 0) return 0.0;
        if (distanceInches <= distTable[0]) return rpmTable[0];
        if (distanceInches >= distTable[last]) return rpmTable[last];

        for (int i = 0; i < last; i++) {
            if (distanceInches <= distTable[i + 1]) {
                double t = (distanceInches - distTable[i]) / (distTable[i + 1] - distTable[i]);
                return rpmTable[i] + t * (rpmTable[i + 1] - rpmTable[i]);
            }
        }
        return rpmTable[last];
    }
}