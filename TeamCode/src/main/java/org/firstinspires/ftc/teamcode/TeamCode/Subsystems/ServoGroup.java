package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;
import com.qualcomm.robotcore.hardware.Servo;

public class ServoGroup {
    private Servo leader, follower;
    public ServoGroup(Servo leader, Servo follower) {
        this.leader = leader;
        this.follower = follower;
    }
    public void setPosition(double position) {
        leader.setPosition(position);
        follower.setPosition(position);
    }
    public double getPositionLeader() {
        return leader.getPosition();
    }
    public void setDirection(Servo.Direction leaderDirection, Servo.Direction followerDirection) {
        leader.setDirection(leaderDirection);
        follower.setDirection(followerDirection);
    }

}
