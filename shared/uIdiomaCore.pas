unit uIdiomaCore;

{$mode objfpc}{$H+}

interface

uses
  Classes, SysUtils{$IFDEF WINDOWS}, Registry{$ENDIF};

type
  TIdiomaInfo = record
    Codigo: string;
    NomeNativo: string;
    InnoNome: string;
  end;

const
  IDIOMAS_SUPORTADOS: array[0..9] of TIdiomaInfo = (
    (Codigo: 'pt'; NomeNativo: 'Português (Brasil)'; InnoNome: 'brazilianportuguese'),
    (Codigo: 'en'; NomeNativo: 'English';            InnoNome: 'english'),
    (Codigo: 'es'; NomeNativo: 'Español';            InnoNome: 'spanish'),
    (Codigo: 'ar'; NomeNativo: 'العربية';            InnoNome: 'arabic'),
    (Codigo: 'hi'; NomeNativo: 'हिन्दी';             InnoNome: 'hindi'),
    (Codigo: 'de'; NomeNativo: 'Deutsch';            InnoNome: 'german'),
    (Codigo: 'fr'; NomeNativo: 'Français';           InnoNome: 'french'),
    (Codigo: 'ru'; NomeNativo: 'Русский';            InnoNome: 'russian'),
    (Codigo: 'ja'; NomeNativo: '日本語';             InnoNome: 'japanese'),
    (Codigo: 'zh'; NomeNativo: '简体中文';           InnoNome: 'chinesesimplified')
  );

function IdiomaAtual: string;
function IndiceIdiomaAtual: Integer;
function NormalizarCodigoIdioma(const ACodigo: string): string;
function NomeNativoIdioma(const ACodigo: string): string;
procedure DefinirIdioma(const ACodigo: string);
function CarregarIdiomaInicial(const AFallback: string = 'pt'): string;
procedure SalvarIdiomaConfig(const ACodigo: string);
function Tr(const ATexto: string): string;
function TrFmt(const ATexto: string; const Args: array of const): string;

implementation

var
  GIdiomaAtual: string = 'pt';
  GChaves: TStringList = nil;
  GValores: TStringList = nil;

function UnescapeLangStr(const S: string): string;
var
  I, Len: Integer;
begin
  Result := '';
  I := 1;
  Len := Length(S);
  while I <= Len do
  begin
    if (S[I] = '\') and (I < Len) then
    begin
      case S[I + 1] of
        'n': Result := Result + #10;
        'r': Result := Result + #13;
        't': Result := Result + #9;
        '\': Result := Result + '\';
      else
        Result := Result + S[I + 1];
      end;
      Inc(I, 2);
    end
    else
    begin
      Result := Result + S[I];
      Inc(I);
    end;
  end;
end;

function NormalizarCodigoIdioma(const ACodigo: string): string;
var
  S: string;
  I: Integer;
begin
  S := LowerCase(Trim(ACodigo));
  if S = '' then
    Exit('pt');

  for I := Low(IDIOMAS_SUPORTADOS) to High(IDIOMAS_SUPORTADOS) do
  begin
    if (S = IDIOMAS_SUPORTADOS[I].Codigo) or
       (S = LowerCase(IDIOMAS_SUPORTADOS[I].InnoNome)) then
      Exit(IDIOMAS_SUPORTADOS[I].Codigo);
  end;

  if (Pos('pt', S) = 1) or (Pos('portug', S) > 0) then Exit('pt');
  if (Pos('en', S) = 1) or (Pos('ingl', S) > 0) or (Pos('engl', S) > 0) then Exit('en');
  if (Pos('es', S) = 1) or (Pos('espan', S) > 0) or (Pos('span', S) > 0) then Exit('es');
  if (Pos('ar', S) = 1) or (Pos('arab', S) > 0) then Exit('ar');
  if (Pos('hi', S) = 1) or (Pos('hind', S) > 0) or (Pos('ind', S) > 0) then Exit('hi');
  if (Pos('de', S) = 1) or (Pos('alem', S) > 0) or (Pos('germ', S) > 0) then Exit('de');
  if (Pos('fr', S) = 1) or (Pos('fran', S) > 0) or (Pos('fren', S) > 0) then Exit('fr');
  if (Pos('ru', S) = 1) or (Pos('russ', S) > 0) then Exit('ru');
  if (Pos('ja', S) = 1) or (Pos('jp', S) = 1) or (Pos('japon', S) > 0) or (Pos('japan', S) > 0) then Exit('ja');
  if (Pos('zh', S) = 1) or (Pos('chin', S) > 0) then Exit('zh');

  Result := 'pt';
end;

function NomeNativoIdioma(const ACodigo: string): string;
var
  Cod: string;
  I: Integer;
begin
  Cod := NormalizarCodigoIdioma(ACodigo);
  for I := Low(IDIOMAS_SUPORTADOS) to High(IDIOMAS_SUPORTADOS) do
    if IDIOMAS_SUPORTADOS[I].Codigo = Cod then
      Exit(IDIOMAS_SUPORTADOS[I].NomeNativo);
  Result := 'Português (Brasil)';
end;

function IdiomaAtual: string;
begin
  Result := GIdiomaAtual;
end;

function IndiceIdiomaAtual: Integer;
var
  I: Integer;
begin
  for I := Low(IDIOMAS_SUPORTADOS) to High(IDIOMAS_SUPORTADOS) do
    if IDIOMAS_SUPORTADOS[I].Codigo = GIdiomaAtual then
      Exit(I);
  Result := 0;
end;

function FindLangFile(const ACodigo: string): string;
var
  AppDir, NomeArq: string;
  Candidatos: array[0..4] of string;
  I: Integer;
begin
  Result := '';
  NomeArq := ACodigo + '.lang';
  AppDir := IncludeTrailingPathDelimiter(ExtractFilePath(ParamStr(0)));
  Candidatos[0] := AppDir + 'lang' + PathDelim + NomeArq;
  Candidatos[1] := ExpandFileName(AppDir + '..' + PathDelim + 'lang' + PathDelim + NomeArq);
  Candidatos[2] := ExpandFileName(AppDir + '..' + PathDelim + '..' + PathDelim + 'lang' + PathDelim + NomeArq);
  Candidatos[3] := IncludeTrailingPathDelimiter(GetAppConfigDir(True)) + 'lang' + PathDelim + NomeArq;
  Candidatos[4] := IncludeTrailingPathDelimiter(GetAppConfigDir(False)) + 'lang' + PathDelim + NomeArq;

  for I := Low(Candidatos) to High(Candidatos) do
    if FileExists(Candidatos[I]) then
      Exit(Candidatos[I]);
end;

function ReadLangFromCfg(const ACfgPath: string): string;
var
  SL: TStringList;
  I, P: Integer;
  L, K: string;
begin
  Result := '';
  if not FileExists(ACfgPath) then
    Exit;
  SL := TStringList.Create;
  try
    SL.LoadFromFile(ACfgPath);
    for I := 0 to SL.Count - 1 do
    begin
      L := Trim(SL[I]);
      if (L = '') or (L[1] = '#') or (L[1] = ';') then
        Continue;
      P := Pos('=', L);
      if P > 0 then
      begin
        K := UpperCase(Trim(Copy(L, 1, P - 1)));
        if (K = 'IDIOMA') or (K = 'LANGUAGE') or (K = 'LANG') then
          Exit(Trim(Copy(L, P + 1, MaxInt)));
      end;
    end;
  finally
    SL.Free;
  end;
end;

function CarregarIdiomaInicial(const AFallback: string = 'pt'): string;
var
  AppDir, UserCfg, AppCfg, Val: string;
  {$IFDEF WINDOWS}
  Reg: TRegistry;
  {$ENDIF}
begin
  Val := '';
  AppDir := IncludeTrailingPathDelimiter(ExtractFilePath(ParamStr(0)));
  UserCfg := IncludeTrailingPathDelimiter(GetAppConfigDir(False)) + 'idioma.cfg';
  AppCfg := AppDir + 'idioma.cfg';

  if FileExists(UserCfg) then
    Val := ReadLangFromCfg(UserCfg);
  if (Val = '') and FileExists(AppCfg) then
    Val := ReadLangFromCfg(AppCfg);

  {$IFDEF WINDOWS}
  if Val = '' then
  begin
    Reg := TRegistry.Create(KEY_READ);
    try
      Reg.RootKey := HKEY_CURRENT_USER;
      if Reg.OpenKeyReadOnly('Software\Maurinsoft\Fila') and Reg.ValueExists('Language') then
        Val := Reg.ReadString('Language');
    finally
      Reg.Free;
    end;
  end;
  if Val = '' then
  begin
    Reg := TRegistry.Create(KEY_READ);
    try
      Reg.RootKey := HKEY_LOCAL_MACHINE;
      if Reg.OpenKeyReadOnly('Software\Maurinsoft\Fila') and Reg.ValueExists('Language') then
        Val := Reg.ReadString('Language');
    finally
      Reg.Free;
    end;
  end;
  {$ENDIF}

  if Val = '' then
    Val := AFallback;

  Result := NormalizarCodigoIdioma(Val);
  DefinirIdioma(Result);
end;

procedure SalvarIdiomaConfig(const ACodigo: string);
var
  Cod, AppDir, UserDir, CfgPath: string;
  SL: TStringList;
  {$IFDEF WINDOWS}
  Reg: TRegistry;
  {$ENDIF}
begin
  Cod := NormalizarCodigoIdioma(ACodigo);
  AppDir := IncludeTrailingPathDelimiter(ExtractFilePath(ParamStr(0)));
  SL := TStringList.Create;
  try
    SL.Add('IDIOMA=' + Cod);
    try
      CfgPath := AppDir + 'idioma.cfg';
      SL.SaveToFile(CfgPath);
    except
      { Program Files may be read-only for standard users }
    end;

    try
      UserDir := IncludeTrailingPathDelimiter(GetAppConfigDir(False));
      ForceDirectories(UserDir);
      SL.SaveToFile(UserDir + 'idioma.cfg');
    except
    end;
  finally
    SL.Free;
  end;

  {$IFDEF WINDOWS}
  Reg := TRegistry.Create(KEY_WRITE);
  try
    Reg.RootKey := HKEY_CURRENT_USER;
    if Reg.OpenKey('Software\Maurinsoft\Fila', True) then
      Reg.WriteString('Language', Cod);
  finally
    Reg.Free;
  end;
  {$ENDIF}
end;

procedure LimparDicionario;
begin
  if Assigned(GChaves) then
    GChaves.Clear;
  if Assigned(GValores) then
    GValores.Clear;
end;

procedure DefinirIdioma(const ACodigo: string);
var
  Cod, Caminho, Linha, Chave, Valor: string;
  SL: TStringList;
  I, P, PosVal: Integer;
begin
  Cod := NormalizarCodigoIdioma(ACodigo);
  GIdiomaAtual := Cod;

  if not Assigned(GChaves) then
  begin
    GChaves := TStringList.Create;
    GChaves.CaseSensitive := True;
    GChaves.UseLocale := False;
    GChaves.Sorted := True;
    GChaves.Duplicates := dupIgnore;
  end;
  if not Assigned(GValores) then
    GValores := TStringList.Create;

  LimparDicionario;
  if Cod = 'pt' then
    Exit;

  Caminho := FindLangFile(Cod);
  if Caminho = '' then
    Exit;

  SL := TStringList.Create;
  try
    SL.LoadFromFile(Caminho);
    for I := 0 to SL.Count - 1 do
    begin
      Linha := SL[I];
      if (Linha = '') or (Linha[1] = '#') then
        Continue;
      P := Pos(#9, Linha);
      if P <= 1 then
        Continue;
      Chave := UnescapeLangStr(Copy(Linha, 1, P - 1));
      Valor := UnescapeLangStr(Copy(Linha, P + 1, MaxInt));
      if (Chave <> '') and (Valor <> '') then
      begin
        if not GChaves.Find(Chave, PosVal) then
        begin
          PosVal := GValores.Add(Valor);
          GChaves.AddObject(Chave, TObject(PtrInt(PosVal)));
        end;
      end;
    end;
  finally
    SL.Free;
  end;
end;

function Tr(const ATexto: string): string;
var
  Idx, ValIdx: Integer;
begin
  if (ATexto = '') or (GIdiomaAtual = 'pt') or (not Assigned(GChaves)) or (GChaves.Count = 0) then
    Exit(ATexto);

  if GChaves.Find(ATexto, Idx) then
  begin
    ValIdx := PtrInt(GChaves.Objects[Idx]);
    if (ValIdx >= 0) and (ValIdx < GValores.Count) and (GValores[ValIdx] <> '') then
      Exit(GValores[ValIdx]);
  end;

  Result := ATexto;
end;

function TrFmt(const ATexto: string; const Args: array of const): string;
begin
  Result := Format(Tr(ATexto), Args);
end;

finalization
  FreeAndNil(GChaves);
  FreeAndNil(GValores);

end.
