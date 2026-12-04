package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.mechanisms.TestBenchServos;
@TeleOp
@Disabled
public class servoExample extends OpMode{
    TestBenchServos bench = new TestBenchServos();

    @Override
    public void init() {
        bench.init(hardwareMap);

    }


    @Override
    public void loop() {
        if (gamepad1.a){
            bench.setServoPos(-1.0);

        }
        else {
            bench.setServoRot(1.0);

        }

        if (gamepad1.b) {
            bench.setServoRot(1.0);


        }
        else {
            bench.setServoRot(0);

        }
    }
}




