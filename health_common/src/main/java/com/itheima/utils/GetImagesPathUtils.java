package com.itheima.utils;


public class GetImagesPathUtils {
    public GetImagesPathUtils() {
    }

    public static String getPath() {
        //线下
        String testPath = System.getProperty("user.dir") + "\\health_backend\\src\\main\\resources\\static\\images\\";
        return testPath;
    }
}
