package com.healthboot.utils;


public class GetFreeMarkerOutPath {

    public GetFreeMarkerOutPath() {
    }

    public static String outPutPath() {
        //线下
        String testPath = System.getProperty("user.dir").replaceAll("\\\\", "/") + "/health_parent/health_mobile/src/main/resources/static/staticPages/";
        return testPath;
    }
}
