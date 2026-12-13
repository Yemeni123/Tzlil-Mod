package com.tzlil.patch;

final class FolderPath {
    static String relative(String id){
        if(id==null || !id.startsWith("primary:"))return null;
        String path=id.substring(8);
        if(path.indexOf('\\')>=0 || path.indexOf(':')>=0 || path.indexOf(0)>=0)return null;
        for(String segment:path.split("/",-1))
            if(segment.isEmpty() || segment.equals(".") || segment.equals(".."))return null;
        return path+"/";
    }
}
