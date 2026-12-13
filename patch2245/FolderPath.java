package com.tzlil.patch;

final class FolderPath {
    static String parent(String id){
        if(id==null)return null;
        int colon=id.indexOf(58),slash=id.lastIndexOf(47);
        if(colon<1||slash<=colon+1||!id.substring(0,colon).matches("[a-zA-Z0-9_-]+"))return null;
        if(relative("primary"+id.substring(colon))==null)return null;
        return id.substring(0,slash);
    }
    static boolean nested(String source,String target){
        return (target+"/").toLowerCase(java.util.Locale.ROOT).startsWith((source+"/").toLowerCase(java.util.Locale.ROOT));
    }
    static String relative(String id){
        if(id==null || !id.startsWith("primary:"))return null;
        String path=id.substring(8);
        if(path.indexOf('\\')>=0 || path.indexOf(':')>=0 || path.indexOf(0)>=0)return null;
        for(String segment:path.split("/",-1))
            if(segment.isEmpty() || segment.equals(".") || segment.equals(".."))return null;
        return path+"/";
    }
}
