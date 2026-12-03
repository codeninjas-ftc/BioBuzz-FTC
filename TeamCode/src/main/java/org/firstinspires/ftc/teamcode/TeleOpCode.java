package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.Range;

@TeleOp(name = "TeleOp", group = "BioBuzz")
public class TeleOpCode extends LinearOpMode {

    // Motors
    private DcMotorEx motor1to1;
    private DcMotorEx motor19_2_A;
    private DcMotorEx motor19_2_B;
    private DcMotorEx motor50_9;

    // Continuous-rotation servos
    private CRServo speedServo1;
    private CRServo speedServo2;
    private CRServo torqueServo;

    // Previous drive powers for smooth acceleration
    private double previousLeftPower = 0;
    private double previousRightPower = 0;

    // Maximum power change per loop
    private static final double SLEW_RATE = 0.05;

    @Override
    public void runOpMode() {

        // Initialize motors
        motor1to1 = hardwareMap.get(DcMotorEx.class, "motor1to1");
        motor19_2_A = hardwareMap.get(DcMotorEx.class, "motor19_2_A");
        motor19_2_B = hardwareMap.get(DcMotorEx.class, "motor19_2_B");
        motor50_9 = hardwareMap.get(DcMotorEx.class, "motor50_9");

        // Initialize servos
        speedServo1 = hardwareMap.get(CRServo.class, "speedServo1");
        speedServo2 = hardwareMap.get(CRServo.class, "speedServo2");
        torqueServo = hardwareMap.get(CRServo.class, "torqueServo");

        // Set motor modes
        motor1to1.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        motor19_2_A.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        motor19_2_B.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        motor50_9.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        // Set motors to brake when power is zero
        motor1to1.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor19_2_A.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor19_2_B.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor50_9.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        /*
         * If one drive motor spins the wrong physical direction,
         * uncomment ONE of these lines:
         *
         * motor19_2_A.setDirection(DcMotor.Direction.REVERSE);
         * motor19_2_B.setDirection(DcMotor.Direction.REVERSE);
         */

        telemetry.addLine("BioBuzz Robot Ready!");
        telemetry.addLine("Press PLAY to start.");
        telemetry.update();

        waitForStart();

        if (isStopRequested()) {
            return;
        }

        while (opModeIsActive()) {

            /*
             * MOVEMENT CONTROLS
             *
             * Right stick up/down = forward and reverse
             * Right stick left/right = turning
             */

            double drive = -gamepad1.right_stick_y;
            double turn = gamepad1.right_stick_x;

            // Dead zone to prevent joystick drift
            if (Math.abs(drive) < 0.05) {
                drive = 0;
            }

            if (Math.abs(turn) < 0.05) {
                turn = 0;
            }

            // Make low-speed movement smoother
            drive = Math.copySign(drive * drive, drive);
            turn = Math.copySign(turn * turn, turn);

            // Reduce turning speed slightly for smoother control
            turn *= 0.75;

            /*
             * Differential drive:
             *
             * Left motor  = forward + turn
             * Right motor = forward - turn
             */
            double leftTarget = drive + turn;
            double rightTarget = drive - turn;

            // Normalize values if either exceeds 1.0
            double maximum = Math.max(
                    1.0,
                    Math.max(
                            Math.abs(leftTarget),
                            Math.abs(rightTarget)
                    )
            );

            leftTarget /= maximum;
            rightTarget /= maximum;

            // Smoothly ramp motor power
            double leftPower = limitPowerChange(
                    previousLeftPower,
                    leftTarget,
                    SLEW_RATE
            );

            double rightPower = limitPowerChange(
                    previousRightPower,
                    rightTarget,
                    SLEW_RATE
            );

            previousLeftPower = leftPower;
            previousRightPower = rightPower;

            // Motor A = left side, Motor B = right side
            motor19_2_A.setPower(leftPower);
            motor19_2_B.setPower(rightPower);

            // 1:1 motor - right trigger
            motor1to1.setPower(
                    Range.clip(gamepad1.right_trigger, -1, 1)
            );

            // 50.9:1 motor - left trigger
            motor50_9.setPower(
                    Range.clip(gamepad1.left_trigger, -1, 1)
            );

            // Speed servo 1 - left trigger
            speedServo1.setPower(
                    Range.clip(gamepad1.left_trigger, -1, 1)
            );

            // Speed servo 2 - left trigger, reversed
            speedServo2.setPower(
                    Range.clip(-gamepad1.left_trigger, -1, 1)
            );

            // Torque servo - full power while right trigger is pressed
            if (gamepad1.right_trigger > 0.05) {
                torqueServo.setPower(1.0);
            } else {
                torqueServo.setPower(0.0);
            }

            // Telemetry
            telemetry.addData("Left Drive Power", leftPower);
            telemetry.addData("Right Drive Power", rightPower);
            telemetry.addData("Drive Input", drive);
            telemetry.addData("Turn Input", turn);

            telemetry.addData("1:1 Motor", motor1to1.getPower());
            telemetry.addData("50.9:1 Motor", motor50_9.getPower());

            telemetry.addData("Speed Servo 1", speedServo1.getPower());
            telemetry.addData("Speed Servo 2", speedServo2.getPower());
            telemetry.addData("Torque Servo", torqueServo.getPower());

            telemetry.update();
        }

        // Stop everything when the OpMode ends
        motor1to1.setPower(0);
        motor19_2_A.setPower(0);
        motor19_2_B.setPower(0);
        motor50_9.setPower(0);

        speedServo1.setPower(0);
        speedServo2.setPower(0);
        torqueServo.setPower(0);
    }

    /**
     * Limits how quickly motor power can change.
     */
    private double limitPowerChange(
            double previousPower,
            double targetPower,
            double maximumChange
    ) {
        double change = targetPower - previousPower;

        change = Range.clip(
                change,
                -maximumChange,
                maximumChange
        );

        return previousPower + change;
    }
}