package io.github.winerar.cube.faces

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.cube.faceName
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt

/** A face whose content comes in a later build: its name and what it will hold. */
@Composable
fun SoonFace(face: FaceId, text: String) {
	Column(Modifier.fillMaxSize().padding(start = Space.s2, top = Space.s4, end = Space.s2)) {
		FaceTitle(faceName(face))
		Txt(text)
	}
}
