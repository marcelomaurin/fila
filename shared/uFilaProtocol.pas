unit uFilaProtocol;

{$mode objfpc}{$H+}

interface

uses
  SysUtils;

const
  FILA_PORT_GUICHE = 8095;
  FILA_PORT_AUX = 8096;
  FILA_PORT_PAINEL = 8196;
  FILA_PORT_TABLET = 8097;

function EncodeCallRequest(AQueueId: Integer; const ADeskId: string): string;
function EncodeTicketResponse(AQueueId: Integer; const ATicket: string): string;
function EncodePanelCall(const ATicket: string; ADeskId, AProtocol: Integer): string;
function EncodeGroup(AGroupId: Integer; const ADescription: string): string;
function EncodeLifecycleCommand(const AAction, ATicket, ADeskId,
  ADetails: string): string;
function EncodeLifecycleResponse(const AAction, ATicket: string;
  AOk: Boolean): string;

function TryParseCallRequest(const AData: string; out AQueueId: Integer;
  out ADeskId: string): Boolean;
function TryParseTicketResponse(const AData: string; out AQueueId: Integer;
  out ATicket: string): Boolean;
function TryParsePanelCall(const AData: string; out ATicket, ADeskId: string): Boolean;
function TryParseLifecycleCommand(const AData: string; out AAction,
  ATicket, ADeskId, ADetails: string): Boolean;
function TryParseLifecycleResponse(const AData: string; out AOk: Boolean;
  out AAction, ATicket: string): Boolean;

{ Protocolo do tablet (porta FILA_PORT_TABLET) - texto simples, cada linha termina em <CR>
    Tablet -> Fila: LISTATICKETS<CR>
    Fila -> Tablet: LISTATICKETS 1=Normal;2=Preferencial<CR>   (filas habilitadas)
    Tablet -> Fila: SOLICITATICKET <fila><CR>
    Fila -> Tablet: TICKET <senha><CR>   ou   ERRO <motivo><CR> }
function EncodeTabletCommand(const ACommand, AArgs: string): string;
function TryParseTabletCommand(const AData: string; out ACommand,
  AArgs: string): Boolean;
function TabletSafeText(const AText: string): string;
function EncodeTabletQueueItem(AQueueId: Integer; const AName: string): string;
function EncodeTabletTicketList(const AItems: array of string): string;
function EncodeTabletTicket(const ATicket: string): string;
function EncodeTabletError(const AReason: string): string;

implementation

function StripLineBreaks(const S: string): string;
begin
  Result := StringReplace(S, #13, '', [rfReplaceAll]);
  Result := StringReplace(Result, #10, '', [rfReplaceAll]);
end;

function EncodeCallRequest(AQueueId: Integer; const ADeskId: string): string;
begin
  Result := 'Fila:' + IntToStr(AQueueId) + #13 + '>' + Trim(ADeskId) + ';';
end;

function EncodeTicketResponse(AQueueId: Integer; const ATicket: string): string;
begin
  Result := 'Fila:' + IntToStr(AQueueId) + ';' + Trim(ATicket) + #13;
end;

function EncodePanelCall(const ATicket: string; ADeskId, AProtocol: Integer): string;
begin
  if AProtocol = 1 then
    Result := 'FILA:' + Trim(ATicket) + '>' + IntToStr(ADeskId) + ';'
  else
    Result := 'Fila:' + Trim(ATicket) + #13 + '>' + IntToStr(ADeskId) + ';';
end;

function EncodeGroup(AGroupId: Integer; const ADescription: string): string;
begin
  Result := 'GRUPO>' + IntToStr(AGroupId) + ':' + ADescription + ';';
end;

function EncodeLifecycleCommand(const AAction, ATicket, ADeskId,
  ADetails: string): string;
begin
  Result := 'ATENDIMENTO:' + UpperCase(Trim(AAction)) + '>' +
    Trim(ATicket) + '>' + Trim(ADeskId) + '>' + Trim(ADetails) + ';';
end;

function EncodeLifecycleResponse(const AAction, ATicket: string;
  AOk: Boolean): string;
begin
  if AOk then
    Result := 'ATENDIMENTO:OK>'
  else
    Result := 'ATENDIMENTO:ERRO>';
  Result := Result + UpperCase(Trim(AAction)) + '>' + Trim(ATicket) + ';';
end;

function TryParseCallRequest(const AData: string; out AQueueId: Integer;
  out ADeskId: string): Boolean;
var
  S, QueueText: string;
  PColon, PBreak, PGreater, PSemi: SizeInt;
begin
  Result := False;
  AQueueId := 0;
  ADeskId := '';

  S := Trim(AData);
  if Pos('Fila:', S) <> 1 then
    Exit;

  PColon := Pos(':', S);
  PBreak := Pos(#13, S);
  PGreater := Pos('>', S);
  PSemi := Pos(';', S);

  if (PColon <= 0) or (PGreater <= PColon) or (PSemi <= PGreater) then
    Exit;

  if (PBreak > PColon) and (PBreak < PGreater) then
    QueueText := Copy(S, PColon + 1, PBreak - PColon - 1)
  else
    QueueText := Copy(S, PColon + 1, PGreater - PColon - 1);

  if not TryStrToInt(Trim(QueueText), AQueueId) then
    Exit;

  ADeskId := Trim(Copy(S, PGreater + 1, PSemi - PGreater - 1));
  Result := (AQueueId >= 1) and (AQueueId <= 5) and (ADeskId <> '');
end;

function TryParseTicketResponse(const AData: string; out AQueueId: Integer;
  out ATicket: string): Boolean;
var
  S, QueueText: string;
  PColon, PSemi, PEnd: SizeInt;
begin
  Result := False;
  AQueueId := 0;
  ATicket := '';

  S := AData;
  if Pos('Fila:', S) <> 1 then
    Exit;

  PColon := Pos(':', S);
  PSemi := Pos(';', S);
  if (PColon <= 0) or (PSemi <= PColon) then
    Exit;

  QueueText := Copy(S, PColon + 1, PSemi - PColon - 1);
  if not TryStrToInt(Trim(QueueText), AQueueId) then
    Exit;

  PEnd := Pos(#13, S);
  if PEnd <= PSemi then
    PEnd := Length(S) + 1;

  ATicket := Trim(StripLineBreaks(Copy(S, PSemi + 1, PEnd - PSemi - 1)));
  Result := (AQueueId >= 1) and (AQueueId <= 5) and (ATicket <> '');
end;

function TryParsePanelCall(const AData: string; out ATicket, ADeskId: string): Boolean;
var
  S: string;
  PColon, PGreater, PSemi: SizeInt;
begin
  Result := False;
  ATicket := '';
  ADeskId := '';

  S := AData;
  if (Pos('FILA:', UpperCase(S)) <> 1) then
    Exit;

  PColon := Pos(':', S);
  PGreater := Pos('>', S);
  PSemi := Pos(';', S);
  if (PColon <= 0) or (PGreater <= PColon) or (PSemi <= PGreater) then
    Exit;

  ATicket := Trim(StripLineBreaks(Copy(S, PColon + 1, PGreater - PColon - 1)));
  ADeskId := Trim(StripLineBreaks(Copy(S, PGreater + 1, PSemi - PGreater - 1)));

  Result := (ATicket <> '') and (ADeskId <> '');
end;

function TryParseLifecycleCommand(const AData: string; out AAction,
  ATicket, ADeskId, ADetails: string): Boolean;
var
  S, Payload: string;
  P1, P2, P3, PSemi: SizeInt;
begin
  Result := False;
  AAction := '';
  ATicket := '';
  ADeskId := '';
  ADetails := '';

  S := Trim(AData);
  if Pos('ATENDIMENTO:', UpperCase(S)) <> 1 then
    Exit;

  Payload := Copy(S, Length('ATENDIMENTO:') + 1, MaxInt);
  P1 := Pos('>', Payload);
  if P1 <= 1 then Exit;
  AAction := UpperCase(Trim(Copy(Payload, 1, P1 - 1)));
  Delete(Payload, 1, P1);

  P2 := Pos('>', Payload);
  if P2 <= 1 then Exit;
  ATicket := Trim(Copy(Payload, 1, P2 - 1));
  Delete(Payload, 1, P2);

  P3 := Pos('>', Payload);
  if P3 <= 0 then Exit;
  ADeskId := Trim(Copy(Payload, 1, P3 - 1));
  Delete(Payload, 1, P3);

  PSemi := Pos(';', Payload);
  if PSemi <= 0 then Exit;
  ADetails := Trim(Copy(Payload, 1, PSemi - 1));

  Result := (AAction = 'INICIAR') or (AAction = 'FINALIZAR') or
    (AAction = 'AUSENTE') or (AAction = 'CANCELAR');
  Result := Result and (ATicket <> '');
end;

function TryParseLifecycleResponse(const AData: string; out AOk: Boolean;
  out AAction, ATicket: string): Boolean;
var
  S, Payload, Status: string;
  P1, P2, PSemi: SizeInt;
begin
  Result := False;
  AOk := False;
  AAction := '';
  ATicket := '';

  S := Trim(AData);
  if Pos('ATENDIMENTO:', UpperCase(S)) <> 1 then
    Exit;

  Payload := Copy(S, Length('ATENDIMENTO:') + 1, MaxInt);
  P1 := Pos('>', Payload);
  if P1 <= 1 then Exit;
  Status := UpperCase(Trim(Copy(Payload, 1, P1 - 1)));
  Delete(Payload, 1, P1);

  P2 := Pos('>', Payload);
  if P2 <= 1 then Exit;
  AAction := UpperCase(Trim(Copy(Payload, 1, P2 - 1)));
  Delete(Payload, 1, P2);

  PSemi := Pos(';', Payload);
  if PSemi <= 1 then Exit;
  ATicket := Trim(Copy(Payload, 1, PSemi - 1));

  if (Status <> 'OK') and (Status <> 'ERRO') then
    Exit;

  AOk := Status = 'OK';
  Result := (AAction <> '') and (ATicket <> '');
end;

function EncodeTabletCommand(const ACommand, AArgs: string): string;
begin
  Result := UpperCase(Trim(ACommand));
  if Trim(AArgs) <> '' then
    Result := Result + ' ' + Trim(AArgs);
  Result := Result + #13;
end;

function TryParseTabletCommand(const AData: string; out ACommand,
  AArgs: string): Boolean;
var
  S: string;
  PSpace: SizeInt;
begin
  ACommand := '';
  AArgs := '';
  S := Trim(StripLineBreaks(AData));
  PSpace := Pos(' ', S);
  if PSpace > 0 then
  begin
    ACommand := UpperCase(Copy(S, 1, PSpace - 1));
    AArgs := Trim(Copy(S, PSpace + 1, MaxInt));
  end
  else
    ACommand := UpperCase(S);
  Result := ACommand <> '';
end;

function TabletSafeText(const AText: string): string;
const
  Reserved: array[0..3] of Char = (';', '=', #13, #10);
var
  C: Char;
begin
  Result := AText;
  for C in Reserved do
    Result := StringReplace(Result, C, ' ', [rfReplaceAll]);
  Result := Trim(Result);
end;

function EncodeTabletQueueItem(AQueueId: Integer; const AName: string): string;
begin
  Result := IntToStr(AQueueId) + '=' + TabletSafeText(AName);
end;

function EncodeTabletTicketList(const AItems: array of string): string;
var
  I: Integer;
begin
  Result := 'LISTATICKETS ';
  for I := Low(AItems) to High(AItems) do
  begin
    if I > Low(AItems) then
      Result := Result + ';';
    Result := Result + AItems[I];
  end;
  Result := Result + #13;
end;

function EncodeTabletTicket(const ATicket: string): string;
begin
  Result := 'TICKET ' + TabletSafeText(ATicket) + #13;
end;

function EncodeTabletError(const AReason: string): string;
begin
  Result := 'ERRO ' + TabletSafeText(AReason) + #13;
end;

end.
