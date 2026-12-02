package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.mechanisms.TestBench;
@Autonomous
@Disabled

public class StateIntegerPractice extends OpMode {
    TestBench bench = new TestBench();
    enum State {
        WAIT_FOR_A,
        WAIT_FOR_B,
        WAIT_FOR_X,
        FINISHED
    }

    State state = State.WAIT_FOR_A;

    @Override
    public void init() {
        bench.init(hardwareMap);
        state = State.WAIT_FOR_A;

    }


    @Override
    public void loop() {
        telemetry.addData("Cur State", state);
        switch (state) {
            case WAIT_FOR_A:

                telemetry.addLine("to exit state, press A");
                if (gamepad1.a) {
                    state = State.WAIT_FOR_B;
                }
                break;
            case WAIT_FOR_B:
             telemetry.addLine("To exit state, press B");
                     if (gamepad1.b) {
                         state = State.WAIT_FOR_X;
                     }
                     break;
            case WAIT_FOR_X:
                     telemetry.addLine("to exit state, press X");
                     if (gamepad1.x) {
                         state = State.FINISHED;
                     }
                     break;
            default:
                telemetry.addLine("Auto State machine finished");

        }

    }
}
