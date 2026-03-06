package com.malinghan.marketpulse.message;

public abstract class Event {
    public abstract String getTopic();
    public abstract String getEvent();
    public abstract String getKey();

    public static String oneAtOneTopic(Object oneAt, Object one) {
        return oneAt + "@" + one;
    }

    public static String oneAtTwoTopic(Object oneAt, Object one, Object two) {
        return oneAt + "@" + one + "," + two;
    }
}
