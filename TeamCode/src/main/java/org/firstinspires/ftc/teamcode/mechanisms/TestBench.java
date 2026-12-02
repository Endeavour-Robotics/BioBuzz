package org.firstinspires.ftc.teamcode.mechanisms;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.DigitalChannel;
import com.qualcomm.robotcore.hardware.HardwareMap;
@Disabled
public class TestBench {
    private DigitalChannel touchSensor;
    private double ticksPerRev;
    private DcMotor motor;

    public void init(HardwareMap hwMap) {
        motor = hwMap.get(DcMotor.class, "motor");
        motor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        touchSensor = hwMap.get(DigitalChannel.class, "touch sensor");
        touchSensor.setMode(DigitalChannel.Mode.INPUT);
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor.setDirection(DcMotorSimple.Direction.REVERSE);
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor.setDirection(DcMotorSimple.Direction.REVERSE);
    }

    public void setMotorSpeed(double speed) {
        motor.setPower(speed);

    }

    public double getMotorRevs() {
        return motor.getCurrentPosition() / ticksPerRev;

    }

    public void setMotorZeroBehaviour(DcMotor.ZeroPowerBehavior zeroBehaviour) {
        motor.setZeroPowerBehavior(zeroBehaviour);
    }

    public boolean isTouchSensorReleased() {
        return !touchSensor.getState();
    }

    public boolean isTouchSensorPressed() {
        return !touchSensor.getState();






    }

}



