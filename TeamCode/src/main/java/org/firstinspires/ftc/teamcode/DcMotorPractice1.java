package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.mechanisms.TestBench;
import org.firstinspires.ftc.teamcode.mechanisms.TestBench1;
@TeleOp
public class DcMotorPractice1 extends OpMode {
    TestBench1 bench = new TestBench1();
    TestBench bench1 = new TestBench();

    @Override
    public void init() {
        bench.init(hardwareMap);
    }

    @Override
    public void loop() {
        double motorSpeed = gamepad1.left_stick_y;

        bench.setMotorSpeed(motorSpeed);
        if (bench1.isTouchSensorPressed()) {
            bench.setMotorSpeed(0.5);
        }
            else {
                bench.setMotorSpeed(0.0); // stops the motor
        }
        telemetry.addData("Motor Revs", bench.getMotorRevs());
    }
}
/*
1. add a method on your testbench that alows you to change the brake behavirous FrOm
your opmode. on A pressed, set brake, on B pressed, set float.

 */