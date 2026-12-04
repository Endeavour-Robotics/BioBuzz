package org.firstinspires.ftc.teamcode.pedro.TechTitans;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.pedropathing.tuning.autotune.Procedure;
import com.pedropathing.tuning.autotune.Tuner;

<<<<<<< HEAD:TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Pedro/TechTitans/Tuning.java
import org.firstinspires.ftc.teamcode.Pedro.RoboWarriors.Constants;
import org.firstinspires.ftc.teamcode.Pedro.procedures.ForesightTuner;
import org.firstinspires.ftc.teamcode.Pedro.procedures.MecanumTuner;
import org.firstinspires.ftc.teamcode.Pedro.procedures.PinpointTuner;
import org.firstinspires.ftc.teamcode.Pedro.procedures.Tests;
=======
import org.firstinspires.ftc.teamcode.pedro.procedures.MecanumTuner;
>>>>>>> 89a5b808ebc16fdfe22c0024148627610e4a7a78:TeamCode/src/main/java/org/firstinspires/ftc/teamcode/pedro/TechTitans/Tuning.java

@Deprecated
public class Tuning {
    @Tuner
    public static Procedure mecanumTuner() {
        return new MecanumTuner();
    }


    @Tuner
    public static Procedure pinpointTuner() {
        return new PinpointTuner();
    }

    @Tuner
    public static Procedure tests() {
        return new Tests(hardwareMap -> new Mecanum(hardwareMap, Constants.drivetrainConfig), (hardwareMap -> new PinpointLocalizer(hardwareMap, Constants.localizerConfig)), null);
    }

    @Tuner
    public static Procedure foresightTuner() {
        return new ForesightTuner((hardwareMap) -> new PinpointLocalizer(hardwareMap, Constants.localizerConfig), (hardwareMap) -> new Mecanum(hardwareMap, Constants.drivetrainConfig));
    }
}
