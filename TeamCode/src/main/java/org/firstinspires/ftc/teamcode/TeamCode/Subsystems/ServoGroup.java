package org.firstinspires.ftc.teamcode.TeamCode.Subsystems;

import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.ServoImplEx;

public class ServoGroup {
    private ServoImplEx leader, follower;
    public ServoGroup(ServoImplEx leader, ServoImplEx follower) {
        this.leader = leader;
        this.follower = follower;
    }
    public void setPosition(double position) {
        if (leader != null) leader.setPosition(position);
        if (follower != null) follower.setPosition(position);
    }
    public double getPositionLeader() {
        return leader != null ? leader.getPosition() : 0.0;
    }
    public void setDirection(Servo.Direction leaderDirection, Servo.Direction followerDirection) {
        if (leader != null) leader.setDirection(leaderDirection);
        if (follower != null) follower.setDirection(followerDirection);
    }
    public void setPwmRange(double minUs, double maxUs) {
        if (leader instanceof ServoImplEx) {
            ((ServoImplEx) leader).setPwmRange(new PwmControl.PwmRange(minUs, maxUs));
        }
        if (follower instanceof ServoImplEx) {
            ((ServoImplEx) follower).setPwmRange(new PwmControl.PwmRange(minUs, maxUs));
        }
    }
}
