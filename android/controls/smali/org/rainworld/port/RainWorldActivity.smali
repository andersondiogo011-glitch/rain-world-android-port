.class public Lorg/rainworld/port/RainWorldActivity;
.super Lcom/unity3d/player/UnityPlayerActivity;

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Lcom/unity3d/player/UnityPlayerActivity;-><init>()V
    return-void
.end method

.method protected onCreate(Landroid/os/Bundle;)V
    .locals 3
    invoke-super {p0, p1}, Lcom/unity3d/player/UnityPlayerActivity;->onCreate(Landroid/os/Bundle;)V
    iget-object v0, p0, Lcom/unity3d/player/UnityPlayerActivity;->mUnityPlayer:Lcom/unity3d/player/UnityPlayer;
    new-instance v1, Lcom/unity3d/player/TouchOverlay;
    invoke-direct {v1, p0, v0}, Lcom/unity3d/player/TouchOverlay;-><init>(Landroid/content/Context;Lcom/unity3d/player/UnityPlayer;)V
    new-instance v0, Landroid/view/ViewGroup$LayoutParams;
    const/4 v2, -0x1
    invoke-direct {v0, v2, v2}, Landroid/view/ViewGroup$LayoutParams;-><init>(II)V
    invoke-virtual {p0, v1, v0}, Landroid/app/Activity;->addContentView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V
    return-void
.end method
