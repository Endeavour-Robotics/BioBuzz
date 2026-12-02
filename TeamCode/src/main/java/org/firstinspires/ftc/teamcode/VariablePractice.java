package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

@TeleOp(name = "Variable Practice", group = "Test")
@Disabled
public class VariablePractice extends OpMode {

    @Override
    public void init() {
        int teamNumber = 31767;
        double moterSpeed = 0.75;
        boolean clawClosed = true;
        telemetry.addData("Team Number", teamNumber);
        telemetry.addData("motor speed", moterSpeed);
        telemetry.addData("claw closed", clawClosed);


    }
    @Override
    public void loop() {

    }
}
