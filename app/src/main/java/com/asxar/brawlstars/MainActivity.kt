
Box(
    Modifier
        .fillMaxWidth()
        .height(145.dp)
        .background(
            Brush.verticalGradient(
                listOf(
                    Color(0xFF322343),
                    Color(0xFF191B2A)
                )
            )
        ),
    contentAlignment = Alignment.Center
) {
    SubcomposeAsyncImage(
        model = entry.second,
        contentDescription = entry.first,
        modifier = Modifier.fillMaxSize().padding(7.dp),
        loading = { ImagePlaceholder() },
        error = { ImagePlaceholder() }
    )
}
