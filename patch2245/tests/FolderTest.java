package com.tzlil.patch;
public class FolderTest {
    public static void main(String[] args){
        assert "primary:Music/שירים".equals(FolderPath.parent("primary:Music/שירים/song.mp3"));
        assert "ABCD-0123:Music".equals(FolderPath.parent("ABCD-0123:Music/a.mp3"));
        for(String s:new String[]{null,"primary:file","primary:../file","bad:/file","primary:A//f","primary:A/"})assert FolderPath.parent(s)==null;
        assert FolderPath.nested("primary:Music","primary:music/sub");
        assert FolderPath.nested("primary:Music","primary:Music");
        assert !FolderPath.nested("primary:Music","disk:Music/sub");
        assert !FolderPath.nested("primary:Music","primary:Music2");
        for(String id:new String[]{null,"primary:","primary:/Music","primary:Music/../Download","primary:Music//A","disk:Music","primary:Music/."})
            assert FolderPath.relative(id)==null;
        assert "Music/שירים שלי/".equals(FolderPath.relative("primary:Music/שירים שלי"));
    }
}
