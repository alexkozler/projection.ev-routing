# Lcom/tcc/iap2server/Iap2Service$2;->Iap2SvcStartRouteGuidanceUpdate([Ljava/lang/String;ZZ)Z (from hyundai_kor_v040_261103)
# the item count (v0) through Ev.rgCount before it is written, Ev.rgParams on the parcel (v4) before parameter 2
.method public Iap2SvcStartRouteGuidanceUpdate([Ljava/lang/String;ZZ)Z
.registers 13
const/4 v8, 0x1
const/4 v1, 0x0
const-string v0, "Iap2Service"
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "Iap2SvcStartRouteGuidanceUpdate "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v0, v2}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
iget-object v0, p0, Lcom/tcc/iap2server/Iap2Service$2;->this$0:Lcom/tcc/iap2server/Iap2Service;
invoke-virtual {v0}, Lcom/tcc/iap2server/Iap2Service;->IsValidSvcState()Z
move-result v0
if-nez v0, :cond_2b
const-string v0, "Iap2Service"
const-string v2, " Iap2SvcStartRouteGuidanceUpdate : called before the iap2 is ready"
invoke-static {v0, v2}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
move v0, v1
:goto_2a
return v0
:cond_2b
invoke-static {}, Lcom/tcc/iap2server/Iap2Service;->access$200()Ljava/lang/Object;
move-result-object v3
monitor-enter v3
:try_start_30
invoke-static {}, Lcom/tcc/iap2server/Iap2Service;->access$300()J
move-result-wide v4
const-wide/16 v6, 0x0
cmp-long v0, v4, v6
if-eqz v0, :cond_d5
invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;
move-result-object v4
if-nez p1, :cond_56
const/4 v0, 0x0
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
:cond_44
:goto_44
iget-object v0, p0, Lcom/tcc/iap2server/Iap2Service$2;->this$0:Lcom/tcc/iap2server/Iap2Service;
invoke-static {}, Lcom/tcc/iap2server/Iap2Service;->access$300()J
move-result-wide v1
invoke-static {v0, v1, v2, v4}, Lcom/tcc/iap2server/Iap2Service;->access$7200(Lcom/tcc/iap2server/Iap2Service;JLandroid/os/Parcel;)Z
move-result v0
invoke-virtual {v4}, Landroid/os/Parcel;->recycle()V
:goto_51
monitor-exit v3
goto :goto_2a
:catchall_53
move-exception v0
monitor-exit v3
:try_end_55
.catchall {:try_start_30 .. :try_end_55} :catchall_53
throw v0
:cond_56
move v2, v1
move v0, v1
:goto_58
:try_start_58
array-length v5, p1
if-ge v2, v5, :cond_74
invoke-static {}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getInstance()Lcom/tcc/iap2server/Iap2InitInformationMsg;
move-result-object v5
aget-object v6, p1, v2
invoke-virtual {v5, v6}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->CheckRouteComponentName(Ljava/lang/String;)Z
move-result v5
if-nez v5, :cond_71
const-string v5, "Iap2Service"
const-string v6, " Iap2SvcStartRouteGuidanceUpdate : componentName[i] is invalid"
invoke-static {v5, v6}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
:goto_6e
add-int/lit8 v2, v2, 0x1
goto :goto_58
:cond_71
add-int/lit8 v0, v0, 0x1
goto :goto_6e
:cond_74
if-lez v0, :cond_c8
if-eqz p2, :cond_c1
if-eqz p3, :cond_c1
mul-int/lit8 v0, v0, 0x3
:cond_7c
:goto_7c
invoke-static {v0, p2, p3}, Lepp/ev/Ev;->rgCount(IZZ)I
move-result v0
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
:goto_7f
array-length v0, p1
if-ge v1, v0, :cond_44
invoke-static {}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getInstance()Lcom/tcc/iap2server/Iap2InitInformationMsg;
move-result-object v0
aget-object v2, p1, v1
invoke-virtual {v0, v2}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->CheckRouteComponentName(Ljava/lang/String;)Z
move-result v0
if-ne v0, v8, :cond_be
const/4 v0, 0x3
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
const/16 v0, 0xa
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
const/4 v0, 0x1
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
aget-object v0, p1, v1
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeString(Ljava/lang/String;)V
if-eqz p2, :cond_af
const/4 v0, 0x1
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
const/16 v0, 0xc
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
const/4 v0, 0x1
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
:cond_af
invoke-static {v4}, Lepp/ev/Ev;->rgParams(Landroid/os/Parcel;)V
if-eqz p3, :cond_be
const/4 v0, 0x2
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
const/16 v0, 0xc
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
const/4 v0, 0x1
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
:cond_be
add-int/lit8 v1, v1, 0x1
goto :goto_7f
:cond_c1
if-nez p2, :cond_c5
if-eqz p3, :cond_7c
:cond_c5
mul-int/lit8 v0, v0, 0x2
goto :goto_7c
:cond_c8
const/4 v0, 0x0
invoke-virtual {v4, v0}, Landroid/os/Parcel;->writeInt(I)V
const-string v0, "Iap2Service"
const-string v1, " Iap2SvcStartRouteGuidanceUpdate : can not find the valid component name"
invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
goto/16 :goto_44
:cond_d5
const-string v0, "Iap2Service"
const-string v2, " Iap2SvcStartRouteGuidanceUpdate iAP2 handle is null"
invoke-static {v0, v2}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
:try_end_dc
.catchall {:try_start_58 .. :try_end_dc} :catchall_53
move v0, v1
goto/16 :goto_51
.end method
