# Lcom/tcc/iap2server/Iap2InitInformationMsg;->writeToParcel(Landroid/os/Parcel;I)V (from hyundai_kor_v040_261103)
# Ev.groups first; the body does the same in fewer registers
.method public writeToParcel(Landroid/os/Parcel;I)V
.registers 13
invoke-static {}, Lepp/ev/Ev;->groups()V
const/16 v6, 0x8
const/16 v9, 0xa
const/16 v8, 0xd
const/4 v7, 0x1
const/4 v2, 0x0
new-instance v3, Lcom/tcc/iap2/Iap2NotiMsg;
invoke-direct {v3}, Lcom/tcc/iap2/Iap2NotiMsg;-><init>()V
invoke-virtual {v3}, Lcom/tcc/iap2/Iap2NotiMsg;->getItemGroup()Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v4
new-array v0, v7, [Ljava/lang/String;
sget-object v1, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2Name:Ljava/lang/String;
aput-object v1, v0, v2
invoke-virtual {v4, v2, v9, v0}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Ljava/lang/String;)V
new-array v0, v7, [Ljava/lang/String;
sget-object v1, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2Model:Ljava/lang/String;
aput-object v1, v0, v2
invoke-virtual {v4, v7, v9, v0}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Ljava/lang/String;)V
const/4 v0, 0x2
new-array v1, v7, [Ljava/lang/String;
sget-object v5, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2Manufacturer:Ljava/lang/String;
aput-object v5, v1, v2
invoke-virtual {v4, v0, v9, v1}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Ljava/lang/String;)V
const/4 v0, 0x3
new-array v1, v7, [Ljava/lang/String;
sget-object v5, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2Serial:Ljava/lang/String;
aput-object v5, v1, v2
invoke-virtual {v4, v0, v9, v1}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Ljava/lang/String;)V
const/4 v0, 0x4
new-array v1, v7, [Ljava/lang/String;
sget-object v5, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2FirmwareVer:Ljava/lang/String;
aput-object v5, v1, v2
invoke-virtual {v4, v0, v9, v1}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Ljava/lang/String;)V
const/4 v0, 0x5
new-array v1, v7, [Ljava/lang/String;
sget-object v5, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2HardwareVer:Ljava/lang/String;
aput-object v5, v1, v2
invoke-virtual {v4, v0, v9, v1}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Ljava/lang/String;)V
sget v0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2UsedProductPlanUUID:I
if-ne v0, v7, :cond_60
invoke-virtual {p0}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getWithCarplay()Z
move-result v0
if-eqz v0, :cond_60
const/16 v0, 0x22
new-array v1, v7, [Ljava/lang/String;
sget-object v5, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2ProductPlanUUID:Ljava/lang/String;
aput-object v5, v1, v2
invoke-virtual {v4, v0, v9, v1}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Ljava/lang/String;)V
:cond_60
invoke-virtual {p0}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->isSupportPower()Z
move-result v0
if-nez v0, :cond_210
new-array v0, v7, [I
aput v2, v0, v2
invoke-virtual {v4, v6, v6, v0}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[I)V
const/16 v0, 0x9
const/4 v1, 0x5
new-array v5, v7, [I
aput v2, v5, v2
invoke-virtual {v4, v0, v1, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[I)V
:goto_77
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getEapGroup(Lcom/tcc/iap2/Iap2NotiMsg;)V
const/16 v0, 0xc
new-array v1, v7, [Ljava/lang/String;
sget-object v5, Lcom/tcc/iap2server/Iap2InitInformationMsg;->miAP2CurrentLanguageString:Ljava/lang/String;
aput-object v5, v1, v2
invoke-virtual {v4, v0, v9, v1}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Ljava/lang/String;)V
invoke-direct {p0, v4}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getSupportLanguage(Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
iget v0, p0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2TransportType:I
if-nez v0, :cond_bd
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getUsbHostTransportGroup(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_9b
const/16 v1, 0x10
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_9b
sget v0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2UsedUSBHostHid:I
if-eqz v0, :cond_bd
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getUsbHostHidGroup(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_ae
const/16 v1, 0x17
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_ae
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getUsbHostHidGroup2(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_bd
const/16 v1, 0x17
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_bd
iget-object v0, p0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->mBtComponent:Lcom/tcc/iap2server/Iap2InitInformationMsg$BtComponet;
invoke-virtual {v0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg$BtComponet;->getComponentByIndex(Lcom/tcc/iap2/Iap2NotiMsg;)V
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getiAP2HidPrbGroup(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_d1
const/16 v1, 0x12
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_d1
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getiAP2HidAtpGroup(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_e0
const/16 v1, 0x12
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_e0
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getVehicelInformationGroup(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_ef
const/16 v1, 0x14
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_ef
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getVehicelStatusGroup(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_fe
const/16 v1, 0x15
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_fe
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getLocationInformationGroup(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_10d
const/16 v1, 0x16
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_10d
sget v0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2UsedWirelessTransport:I
if-eqz v0, :cond_126
invoke-virtual {p0}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getWithCarplay()Z
move-result v0
if-eqz v0, :cond_126
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getWirelessTransportGroup(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_126
const/16 v1, 0x18
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_126
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getRouteGuidanceDisplayComponentGroup(Lcom/tcc/iap2/Iap2NotiMsg;)V
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getStartPowerUpdate(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_138
const/16 v1, 0x29
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_138
iget v0, p0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2TransportType:I
if-nez v0, :cond_14b
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getPowerSourceUpdate(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_14b
const/16 v1, 0x2a
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_14b
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getVehicleDefaultValue(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_15a
const/16 v1, 0x2b
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_15a
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getCommunication(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_169
const/16 v1, 0x2c
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_169
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getNowPlaying(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_178
const/16 v1, 0x2d
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_178
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getAuthentication(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_187
const/16 v1, 0x2e
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_187
sget v0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2DevNotiUsedMask:I
invoke-virtual {p0}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getWithCarplay()Z
move-result v1
if-nez v1, :cond_227
and-int/lit8 v0, v0, -0x11
:cond_191
:goto_191
const/16 v1, 0x2f
const/4 v5, 0x6
new-array v6, v7, [I
aput v0, v6, v2
invoke-virtual {v4, v1, v5, v6}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[I)V
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getHid(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_1aa
const/16 v1, 0x30
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_1aa
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getMediaLibraryAccess(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_1b9
const/16 v1, 0x31
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_1b9
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getSupportFeature(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_1c8
const/16 v1, 0x3c
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_1c8
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getLinkSyncParam(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_1d7
const/16 v1, 0x32
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_1d7
invoke-virtual {p0, v3}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getCpI2cAddressParam(Lcom/tcc/iap2/Iap2NotiMsg;)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
move-result-object v0
if-eqz v0, :cond_1e6
const/16 v1, 0x33
new-array v5, v7, [Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;
aput-object v0, v5, v2
invoke-virtual {v4, v1, v8, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)V
:cond_1e6
iget-object v0, p0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->mUnusedCommandList:Ljava/util/Vector;
invoke-virtual {v0}, Ljava/util/Vector;->size()I
move-result v0
if-lez v0, :cond_242
iget-object v0, p0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->mUnusedCommandList:Ljava/util/Vector;
invoke-virtual {v0}, Ljava/util/Vector;->size()I
move-result v5
mul-int/lit8 v0, v5, 0x4
new-array v6, v0, [B
move v1, v2
:goto_1f9
if-ge v1, v5, :cond_23b
mul-int/lit8 v7, v1, 0x4
iget-object v0, p0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->mUnusedCommandList:Ljava/util/Vector;
invoke-virtual {v0, v1}, Ljava/util/Vector;->elementAt(I)Ljava/lang/Object;
move-result-object v0
check-cast v0, Ljava/lang/Integer;
invoke-virtual {v0}, Ljava/lang/Integer;->intValue()I
move-result v0
invoke-virtual {p0, v6, v7, v0}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->IntegerToBytes([BII)V
add-int/lit8 v0, v1, 0x1
move v1, v0
goto :goto_1f9
:cond_210
new-array v0, v7, [I
sget v1, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2PowerSource:I
aput v1, v0, v2
invoke-virtual {v4, v6, v6, v0}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[I)V
const/16 v0, 0x9
const/4 v1, 0x5
new-array v5, v7, [I
sget v6, Lcom/tcc/iap2server/Iap2InitInformationMsg;->iAP2MaxCurrentFromDevice:I
aput v6, v5, v2
invoke-virtual {v4, v0, v1, v5}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[I)V
goto/16 :goto_77
:cond_227
const-string v1, "com.hkmc.software.connectivity.carplay_wireless"
invoke-static {v1}, Lcom/hkmc/Feature;->hasFeature(Ljava/lang/String;)Z
move-result v1
if-nez v1, :cond_191
and-int/lit8 v0, v0, -0x11
invoke-virtual {p0}, Lcom/tcc/iap2server/Iap2InitInformationMsg;->getStepOfSpec()I
move-result v1
if-gez v1, :cond_191
and-int/lit8 v0, v0, -0x21
goto/16 :goto_191
:cond_23b
const/16 v0, 0x3d
const/16 v1, 0xb
invoke-virtual {v4, v0, v1, v6}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(II[B)V
:cond_242
const/16 v0, 0x64
invoke-virtual {v4, v0}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->addObject(I)V
invoke-virtual {v3, p1, v2}, Lcom/tcc/iap2/Iap2NotiMsg;->writeToParcel(Landroid/os/Parcel;I)V
return-void
.end method
