package org.firstinspires.ftc.teamcode.Pedro.RoboWarriors;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

public class Constants {
    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set("FrontLeft");
        c.frontRightName.set("FrontRight");
        c.backLeftName.set("BackLeft");
        c.backRightName.set("BackRight");
        c.frontLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.frontRightDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backRightDirection.set(DcMotorSimple.Direction.REVERSE);
    });

    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
        c.name.set("pinpoint");
        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        c.xPodOffset.set(2.81013548843504);
        c.yPodOffset.set(0.0760474214403648);
        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
        c.globalDistanceUnit.set(DistanceUnit.INCH);
        c.offsetUnits.set(DistanceUnit.INCH);
    });
    public static ForesightConfig foresightConfig = new ForesightConfig(
            c -> {
                Controller primaryTranslationalForward = Controller.proportional(2.4189918205430403);
                Controller secondaryTranslationalForward = Controller.proportional(0.8937528410387783);
                Controller primaryTranslationalLateral = Controller.proportional(0.30178089005014064);
                Controller secondaryTranslationalLateral = Controller.proportional(0.11149997513963292);

                c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward).put(2.5, primaryTranslationalForward));
                c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral).put(2.5, primaryTranslationalLateral));

                c.coast.set(Controller.proportionalFeedforward(0.012776921317140044));
                c.brake.set(Controller.proportionalFeedforward(0.010860383119569036));

                c.headingFeedback.set(Controller.proportional(13264.471193088697));
                c.headingBrakeCoefficients.set(Vector2D.cartesian(0.13552791470290082, -0.01766282728205055));

                c.linearBrakeCoefficients.set(Matrix.diag(0.08069532283291121, 0.06661863014195256));
                c.quadraticBrakeCoefficients.set(Matrix.diag(3.3154000396142365E-4, 6.83860997886433E-4));

                c.maxAchievableForwardVelocity.set(66.89321955701347);
                c.maxAchievableStrafeVelocity.set(54.62157872822037);
                c.naturalForwardDeceleration.set(427.05932398203413);
                c.naturalStrafeDeceleration.set(55.26094885047772);
            }
    );
    public static Follower create(HardwareMap h) {
        return new Follower(
                new PinpointLocalizer(h, localizerConfig),
                new Mecanum(h, drivetrainConfig),
                new Foresight(foresightConfig)
        );
    }
}