package com.tzlil.patch;
public class FolderTest {
    public static void main(String[] args){
        for(String id:new String[]{null,"primary:","primary:/Music","primary:Music/../Download","primary:Music//A","disk:Music","primary:Music/."})
            assert FolderPath.relative(id)==null;
        assert "Music/שירים שלי/".equals(FolderPath.relative("primary:Music/שירים שלי"));
    }
}
