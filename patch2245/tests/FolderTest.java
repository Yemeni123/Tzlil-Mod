package com.tzlil.patch;
public class FolderTest {
    public static void main(String[] args){
        assert FolderPath.nested("primary:Music","primary:music/sub");
        assert FolderPath.nested("primary:Music","primary:Music");
        assert !FolderPath.nested("primary:Music","disk:Music/sub");
        assert !FolderPath.nested("primary:Music","primary:Music2");
        for(String id:new String[]{null,"primary:","primary:/Music","primary:Music/../Download","primary:Music//A","disk:Music","primary:Music/."})
            assert FolderPath.relative(id)==null;
        assert "Music/שירים שלי/".equals(FolderPath.relative("primary:Music/שירים שלי"));
    }
}
