-- Seed kana content and linked practice questions without replacing existing progress.
-- Run the entire script on one DBeaver connection, with stop-on-error enabled.
-- Preserves existing pilot IDs, attempts and completion. Use only with the Nori pilot or empty course.
DROP TEMPORARY TABLE IF EXISTS nori_kana_seed;
CREATE TEMPORARY TABLE nori_kana_seed (
    lesson_no INT, section_no INT, heading VARCHAR(150), tip TEXT, pos INT,
    glyph VARCHAR(10), sound VARCHAR(30), sample_word VARCHAR(100), gloss VARCHAR(150),
    a VARCHAR(50), b VARCHAR(50), c VARCHAR(50), d VARCHAR(50), answer_no INT,
    PRIMARY KEY(lesson_no,section_no,pos)
) CHARACTER SET utf8mb4;
INSERT INTO nori_kana_seed VALUES
    ('1','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','1','あ','a','あめ','Rain','o','u','a','e','3'),
    ('1','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','2','い','i','いぬ','Dog','o','i','a','u','2'),
    ('1','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','3','う','u','うみ','Sea','a','i','e','u','4'),
    ('1','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','4','え','e','えき','Station','a','u','i','e','4'),
    ('1','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','5','お','o','おちゃ','Tea','a','o','u','e','2'),
    ('2','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','1','ア','a','アイス','Ice cream','o','u','a','i','3'),
    ('2','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','2','イ','i','インク','Ink','a','e','o','i','4'),
    ('2','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','3','ウ','u','ウール','Wool','a','u','e','o','2'),
    ('2','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','4','エ','e','エアコン','Air conditioner','e','o','a','u','1'),
    ('2','1','Vowels','Keep each vowel short and steady. Read the row in order, then try it backwards.','5','オ','o','オレンジ','Orange','o','u','e','i','1'),
    ('1','2','K row','Add k before each of the five vowels.','1','か','ka','かさ','Umbrella','ki','ka','ko','ku','2'),
    ('1','2','K row','Add k before each of the five vowels.','2','き','ki','き','Tree','ki','ka','ke','ko','1'),
    ('1','2','K row','Add k before each of the five vowels.','3','く','ku','くつ','Shoes','ka','ku','ki','ko','2'),
    ('1','2','K row','Add k before each of the five vowels.','4','け','ke','けむり','Smoke','ko','ku','ke','ki','3'),
    ('1','2','K row','Add k before each of the five vowels.','5','こ','ko','こえ','Voice','ko','ke','ka','ku','1'),
    ('2','2','K row','Add k before each of the five vowels.','1','カ','ka','カメラ','Camera','ku','ke','ka','ko','3'),
    ('2','2','K row','Add k before each of the five vowels.','2','キ','ki','キウイ','Kiwi','ki','ke','ko','ku','1'),
    ('2','2','K row','Add k before each of the five vowels.','3','ク','ku','クラス','Class','ku','ka','ke','ki','1'),
    ('2','2','K row','Add k before each of the five vowels.','4','ケ','ke','ケーキ','Cake','ko','ke','ku','ki','2'),
    ('2','2','K row','Add k before each of the five vowels.','5','コ','ko','コップ','Cup','ki','ke','ko','ka','3'),
    ('1','3','S row','The second sound is shi. Keep the lips relaxed.','1','さ','sa','さかな','Fish','shi','sa','so','su','2'),
    ('1','3','S row','The second sound is shi. Keep the lips relaxed.','2','し','shi','しお','Salt','se','shi','so','su','2'),
    ('1','3','S row','The second sound is shi. Keep the lips relaxed.','3','す','su','すし','Sushi','sa','su','so','se','2'),
    ('1','3','S row','The second sound is shi. Keep the lips relaxed.','4','せ','se','せかい','World','su','so','se','shi','3'),
    ('1','3','S row','The second sound is shi. Keep the lips relaxed.','5','そ','so','そら','Sky','se','sa','so','su','3'),
    ('2','3','S row','The second sound is shi. Keep the lips relaxed.','1','サ','sa','サラダ','Salad','shi','su','se','sa','4'),
    ('2','3','S row','The second sound is shi. Keep the lips relaxed.','2','シ','shi','シャツ','Shirt','so','su','se','shi','4'),
    ('2','3','S row','The second sound is shi. Keep the lips relaxed.','3','ス','su','スープ','Soup','se','shi','sa','su','4'),
    ('2','3','S row','The second sound is shi. Keep the lips relaxed.','4','セ','se','セーター','Sweater','se','su','sa','so','1'),
    ('2','3','S row','The second sound is shi. Keep the lips relaxed.','5','ソ','so','ソファ','Sofa','shi','sa','se','so','4'),
    ('1','4','T row','Listen for chi and tsu in the middle of the row.','1','た','ta','たまご','Egg','chi','te','ta','tsu','3'),
    ('1','4','T row','Listen for chi and tsu in the middle of the row.','2','ち','chi','ちず','Map','chi','to','ta','te','1'),
    ('1','4','T row','Listen for chi and tsu in the middle of the row.','3','つ','tsu','つき','Moon','te','ta','chi','tsu','4'),
    ('1','4','T row','Listen for chi and tsu in the middle of the row.','4','て','te','て','Hand','tsu','te','chi','ta','2'),
    ('1','4','T row','Listen for chi and tsu in the middle of the row.','5','と','to','とり','Bird','ta','to','te','chi','2'),
    ('2','4','T row','Listen for chi and tsu in the middle of the row.','1','タ','ta','タオル','Towel','te','tsu','ta','to','3'),
    ('2','4','T row','Listen for chi and tsu in the middle of the row.','2','チ','chi','チーズ','Cheese','chi','ta','te','tsu','1'),
    ('2','4','T row','Listen for chi and tsu in the middle of the row.','3','ツ','tsu','ツアー','Tour','ta','tsu','to','chi','2'),
    ('2','4','T row','Listen for chi and tsu in the middle of the row.','4','テ','te','テレビ','Television','te','tsu','chi','to','1'),
    ('2','4','T row','Listen for chi and tsu in the middle of the row.','5','ト','to','トマト','Tomato','to','tsu','ta','chi','1'),
    ('1','5','N row','Touch the ridge behind your upper teeth for n.','1','な','na','なつ','Summer','na','ne','nu','no','1'),
    ('1','5','N row','Touch the ridge behind your upper teeth for n.','2','に','ni','にく','Meat','ne','ni','nu','na','2'),
    ('1','5','N row','Touch the ridge behind your upper teeth for n.','3','ぬ','nu','ぬの','Cloth','ni','ne','nu','no','3'),
    ('1','5','N row','Touch the ridge behind your upper teeth for n.','4','ね','ne','ねこ','Cat','na','no','ne','nu','3'),
    ('1','5','N row','Touch the ridge behind your upper teeth for n.','5','の','no','のり','Seaweed','ne','nu','na','no','4'),
    ('2','5','N row','Touch the ridge behind your upper teeth for n.','1','ナ','na','ナイフ','Knife','nu','ne','na','no','3'),
    ('2','5','N row','Touch the ridge behind your upper teeth for n.','2','ニ','ni','ニュース','News','no','ne','ni','na','3'),
    ('2','5','N row','Touch the ridge behind your upper teeth for n.','3','ヌ','nu','ヌードル','Noodles','ne','no','nu','na','3'),
    ('2','5','N row','Touch the ridge behind your upper teeth for n.','4','ネ','ne','ネクタイ','Necktie','no','na','ne','ni','3'),
    ('2','5','N row','Touch the ridge behind your upper teeth for n.','5','ノ','no','ノート','Notebook','na','no','ni','nu','2'),
    ('1','6','H row','For fu, blow gently between both lips. The topic particle は is pronounced wa.','1','は','ha','はな','Flower','hi','he','fu','ha','4'),
    ('1','6','H row','For fu, blow gently between both lips. The topic particle は is pronounced wa.','2','ひ','hi','ひ','Fire','ho','ha','fu','hi','4'),
    ('1','6','H row','For fu, blow gently between both lips. The topic particle は is pronounced wa.','3','ふ','fu','ふね','Boat','ho','hi','ha','fu','4'),
    ('1','6','H row','For fu, blow gently between both lips. The topic particle は is pronounced wa.','4','へ','he','へや','Room','hi','ha','he','fu','3'),
    ('1','6','H row','For fu, blow gently between both lips. The topic particle は is pronounced wa.','5','ほ','ho','ほし','Star','hi','fu','he','ho','4'),
    ('2','6','H row','For フ, blow gently between both lips.','1','ハ','ha','ハム','Ham','he','ha','hi','fu','2'),
    ('2','6','H row','For フ, blow gently between both lips.','2','ヒ','hi','ヒント','Hint','he','hi','fu','ha','2'),
    ('2','6','H row','For フ, blow gently between both lips.','3','フ','fu','フルーツ','Fruit','hi','ho','ha','fu','4'),
    ('2','6','H row','For フ, blow gently between both lips.','4','ヘ','he','ヘルメット','Helmet','ho','hi','ha','he','4'),
    ('2','6','H row','For フ, blow gently between both lips.','5','ホ','ho','ホテル','Hotel','ho','ha','hi','fu','1'),
    ('1','7','M row','Close both lips before each vowel.','1','ま','ma','まど','Window','mi','ma','mo','me','2'),
    ('1','7','M row','Close both lips before each vowel.','2','み','mi','みず','Water','mo','ma','me','mi','4'),
    ('1','7','M row','Close both lips before each vowel.','3','む','mu','むし','Insect','mu','mo','me','mi','1'),
    ('1','7','M row','Close both lips before each vowel.','4','め','me','め','Eye','ma','mi','mu','me','4'),
    ('1','7','M row','Close both lips before each vowel.','5','も','mo','もも','Peach','me','mi','mu','mo','4'),
    ('2','7','M row','Close both lips before each vowel.','1','マ','ma','マスク','Mask','mo','mu','mi','ma','4'),
    ('2','7','M row','Close both lips before each vowel.','2','ミ','mi','ミルク','Milk','mu','mo','me','mi','4'),
    ('2','7','M row','Close both lips before each vowel.','3','ム','mu','ムース','Mousse','me','mi','mu','mo','3'),
    ('2','7','M row','Close both lips before each vowel.','4','メ','me','メロン','Melon','mu','ma','mi','me','4'),
    ('2','7','M row','Close both lips before each vowel.','5','モ','mo','モデル','Model','mo','mi','ma','me','1'),
    ('1','8','Y row','Only ya, yu and yo occur in this row.','1','や','ya','やま','Mountain','yu','su','ya','yo','3'),
    ('1','8','Y row','Only ya, yu and yo occur in this row.','2','ゆ','yu','ゆき','Snow','yu','ya','yo','so','1'),
    ('1','8','Y row','Only ya, yu and yo occur in this row.','3','よ','yo','よる','Night','ha','yo','yu','ya','2'),
    ('2','8','Y row','Only ya, yu and yo occur in this row.','1','ヤ','ya','ヤクルト','Yakult','yo','ya','so','yu','2'),
    ('2','8','Y row','Only ya, yu and yo occur in this row.','2','ユ','yu','ユニフォーム','Uniform','ya','yo','yu','wa','3'),
    ('2','8','Y row','Only ya, yu and yo occur in this row.','3','ヨ','yo','ヨーグルト','Yogurt','ya','re','yu','yo','4'),
    ('1','9','R row','Tap the tongue lightly behind the upper teeth.','1','ら','ra','らいねん','Next year','ra','ru','re','ri','1'),
    ('1','9','R row','Tap the tongue lightly behind the upper teeth.','2','り','ri','りんご','Apple','ru','ri','ra','ro','2'),
    ('1','9','R row','Tap the tongue lightly behind the upper teeth.','3','る','ru','るす','Absence','ra','re','ru','ro','3'),
    ('1','9','R row','Tap the tongue lightly behind the upper teeth.','4','れ','re','れい','Example','re','ro','ri','ra','1'),
    ('1','9','R row','Tap the tongue lightly behind the upper teeth.','5','ろ','ro','ろく','Six','ri','re','ro','ru','3'),
    ('2','9','R row','Tap the tongue lightly behind the upper teeth.','1','ラ','ra','ラジオ','Radio','ra','re','ro','ri','1'),
    ('2','9','R row','Tap the tongue lightly behind the upper teeth.','2','リ','ri','リボン','Ribbon','ri','ru','re','ro','1'),
    ('2','9','R row','Tap the tongue lightly behind the upper teeth.','3','ル','ru','ルール','Rule','re','ru','ri','ro','2'),
    ('2','9','R row','Tap the tongue lightly behind the upper teeth.','4','レ','re','レモン','Lemon','ra','ri','ru','re','4'),
    ('2','9','R row','Tap the tongue lightly behind the upper teeth.','5','ロ','ro','ロボット','Robot','ro','ru','ri','ra','1'),
    ('1','10','W row and final N','を is usually pronounced o as an object marker. ん occupies one beat.','1','わ','wa','わに','Crocodile','o','n','wa','ma','3'),
    ('1','10','W row and final N','を is usually pronounced o as an object marker. ん occupies one beat.','2','を','o','ほんをよむ','Read a book','o','ni','wa','n','1'),
    ('1','10','W row and final N','を is usually pronounced o as an object marker. ん occupies one beat.','3','ん','n','ほん','Book','hi','wa','n','o','3'),
    ('2','10','W row and final N','ヲ is usually pronounced o as an object marker. ン occupies one beat.','1','ワ','wa','ワイン','Wine','so','n','o','wa','4'),
    ('2','10','W row and final N','ヲ is usually pronounced o as an object marker. ン occupies one beat.','2','ヲ','o','ヲ','Object particle in katakana','ya','o','wa','n','2'),
    ('2','10','W row and final N','ヲ is usually pronounced o as an object marker. ン occupies one beat.','3','ン','n','パン','Bread','o','wa','fu','n','4'),
    ('3','1','Hiragana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','1','が','ga','がくせい','Student','ga','ge','go','gu','1'),
    ('3','1','Hiragana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','2','ぎ','gi','ぎん','Silver','ge','gu','go','gi','4'),
    ('3','1','Hiragana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','3','ぐ','gu','ぐあい','Condition','ge','ga','gu','go','3'),
    ('3','1','Hiragana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','4','げ','ge','げんき','Energetic','ge','go','gu','gi','1'),
    ('3','1','Hiragana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','5','ご','go','ごはん','Rice','go','ga','gu','ge','1'),
    ('3','12','Katakana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','1','ガ','ga','ガラス','Glass','go','gi','ga','ge','3'),
    ('3','12','Katakana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','2','ギ','gi','ギター','Guitar','gi','ga','ge','gu','1'),
    ('3','12','Katakana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','3','グ','gu','グミ','Gummy candy','ga','gi','gu','ge','3'),
    ('3','12','Katakana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','4','ゲ','ge','ゲーム','Game','ge','gi','gu','go','1'),
    ('3','12','Katakana · G row','Two small strokes (dakuten) voice the consonant. K becomes G.','5','ゴ','go','ゴルフ','Golf','ga','gu','gi','go','4'),
    ('3','2','Hiragana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for じ.','1','ざ','za','ざっし','Magazine','zo','ji','ze','za','4'),
    ('3','2','Hiragana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for じ.','2','じ','ji','じかん','Time','zu','ze','za','ji','4'),
    ('3','2','Hiragana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for じ.','3','ず','zu','みず','Water','zo','zu','za','ze','2'),
    ('3','2','Hiragana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for じ.','4','ぜ','ze','かぜ','Wind','ji','ze','za','zu','2'),
    ('3','2','Hiragana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for じ.','5','ぞ','zo','ぞう','Elephant','ji','zu','zo','za','3'),
    ('3','13','Katakana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for ジ.','1','ザ','za','ピザ','Pizza','zu','ze','za','zo','3'),
    ('3','13','Katakana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for ジ.','2','ジ','ji','ジャム','Jam','ze','za','zu','ji','4'),
    ('3','13','Katakana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for ジ.','3','ズ','zu','チーズ','Cheese','ji','zu','zo','ze','2'),
    ('3','13','Katakana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for ジ.','4','ゼ','ze','ゼリー','Jelly','zo','ze','ji','zu','2'),
    ('3','13','Katakana · Z row','Two small strokes (dakuten) voice the consonant. S becomes Z, with ji for ジ.','5','ゾ','zo','ゾウ','Elephant','zo','ze','ji','zu','1'),
    ('3','3','Hiragana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ぢ and づ usually sound like じ and ず.','1','だ','da','だれ','Who','de','da','do','zu','2'),
    ('3','3','Hiragana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ぢ and づ usually sound like じ and ず.','2','ぢ','ji','はなぢ','Nosebleed','da','do','ji','zu','3'),
    ('3','3','Hiragana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ぢ and づ usually sound like じ and ず.','3','づ','zu','つづく','Continue','zu','do','de','ji','1'),
    ('3','3','Hiragana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ぢ and づ usually sound like じ and ず.','4','で','de','でんわ','Telephone','da','de','zu','ji','2'),
    ('3','3','Hiragana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ぢ and づ usually sound like じ and ず.','5','ど','do','どこ','Where','do','da','zu','de','1'),
    ('3','14','Katakana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ヂ and ヅ usually sound like ジ and ズ.','1','ダ','da','ダンス','Dance','zu','da','ji','de','2'),
    ('3','14','Katakana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ヂ and ヅ usually sound like ジ and ズ. The example uses katakana for reading practice.','2','ヂ','ji','ハナヂ','Nosebleed','de','da','zu','ji','4'),
    ('3','14','Katakana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ヂ and ヅ usually sound like ジ and ズ. The example uses katakana for reading practice.','3','ヅ','zu','ツヅク','Continue','ji','de','do','zu','4'),
    ('3','14','Katakana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ヂ and ヅ usually sound like ジ and ズ.','4','デ','de','デスク','Desk','da','zu','de','ji','3'),
    ('3','14','Katakana · D row','Two small strokes (dakuten) voice the consonant. T becomes D. ヂ and ヅ usually sound like ジ and ズ.','5','ド','do','ドア','Door','de','da','do','zu','3'),
    ('3','4','Hiragana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','1','ば','ba','ばしょ','Place','bo','bi','ba','be','3'),
    ('3','4','Hiragana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','2','び','bi','えび','Shrimp','bu','bo','bi','be','3'),
    ('3','4','Hiragana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','3','ぶ','bu','ぶた','Pig','ba','bu','bi','bo','2'),
    ('3','4','Hiragana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','4','べ','be','べんり','Convenient','ba','bu','bo','be','4'),
    ('3','4','Hiragana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','5','ぼ','bo','ぼうし','Hat','be','ba','bi','bo','4'),
    ('3','15','Katakana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','1','バ','ba','バス','Bus','bu','ba','be','bo','2'),
    ('3','15','Katakana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','2','ビ','bi','ビル','Building','bo','bu','bi','be','3'),
    ('3','15','Katakana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','3','ブ','bu','ブーツ','Boots','be','bi','bo','bu','4'),
    ('3','15','Katakana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','4','ベ','be','ベッド','Bed','bo','bi','be','ba','3'),
    ('3','15','Katakana · B row','Two small strokes (dakuten) voice the consonant. H becomes B.','5','ボ','bo','ボール','Ball','bo','bu','ba','be','1'),
    ('3','5','Hiragana · P row','A small circle (handakuten) changes H to P.','1','ぱ','pa','ぱん','Bread','pa','pe','po','pi','1'),
    ('3','5','Hiragana · P row','A small circle (handakuten) changes H to P.','2','ぴ','pi','えんぴつ','Pencil','pi','pe','pu','po','1'),
    ('3','5','Hiragana · P row','A small circle (handakuten) changes H to P.','3','ぷ','pu','きっぷ','Ticket','pa','po','pu','pe','3'),
    ('3','5','Hiragana · P row','A small circle (handakuten) changes H to P.','4','ぺ','pe','ぺん','Pen','pi','pa','pe','pu','3'),
    ('3','5','Hiragana · P row','A small circle (handakuten) changes H to P.','5','ぽ','po','さんぽ','Walk','pi','pu','pe','po','4'),
    ('3','16','Katakana · P row','A small circle (handakuten) changes H to P.','1','パ','pa','パンダ','Panda','pe','po','pi','pa','4'),
    ('3','16','Katakana · P row','A small circle (handakuten) changes H to P.','2','ピ','pi','ピアノ','Piano','pu','pa','pi','pe','3'),
    ('3','16','Katakana · P row','A small circle (handakuten) changes H to P.','3','プ','pu','プール','Pool','pa','pi','pu','pe','3'),
    ('3','16','Katakana · P row','A small circle (handakuten) changes H to P.','4','ペ','pe','ペン','Pen','pe','pi','po','pu','1'),
    ('3','16','Katakana · P row','A small circle (handakuten) changes H to P.','5','ポ','po','ポスト','Mailbox','pe','po','pa','pi','2'),
    ('3','6','Hiragana · K and G blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','1','きゃ','kya','きゃく','Guest','kyo','kya','kyu','gya','2'),
    ('3','6','Hiragana · K and G blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','2','きゅ','kyu','きゅうり','Cucumber','gyu','kyu','kyo','gya','2'),
    ('3','6','Hiragana · K and G blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','3','きょ','kyo','きょう','Today','gya','gyo','kyu','kyo','4'),
    ('3','6','Hiragana · K and G blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','4','ぎゃ','gya','ぎゃく','Reverse','gya','kyu','gyu','kyo','1'),
    ('3','6','Hiragana · K and G blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','5','ぎゅ','gyu','ぎゅうにゅう','Milk','gyu','kyo','kyu','gyo','1'),
    ('3','6','Hiragana · K and G blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','6','ぎょ','gyo','きんぎょ','Goldfish','gya','gyu','kyu','gyo','4'),
    ('3','17','Katakana · K and G blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','1','キャ','kya','キャンプ','Camping','kyu','gyu','gya','kya','4'),
    ('3','17','Katakana · K and G blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','2','キュ','kyu','キューブ','Cube','kyu','kyo','gyo','kya','1'),
    ('3','17','Katakana · K and G blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','3','キョ','kyo','キョロキョロ','Looking around','gyo','gyu','kyo','kya','3'),
    ('3','17','Katakana · K and G blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','4','ギャ','gya','ギャラリー','Gallery','kyo','gya','kya','kyu','2'),
    ('3','17','Katakana · K and G blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','5','ギュ','gyu','ギュッ','Tight squeeze','kya','gyo','kyu','gyu','4'),
    ('3','17','Katakana · K and G blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','6','ギョ','gyo','ギョーザ','Dumplings','kyo','kyu','gyu','gyo','4'),
    ('3','7','Hiragana · Sh and J blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','1','しゃ','sha','しゃしん','Photo','shu','sha','jo','ja','2'),
    ('3','7','Hiragana · Sh and J blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','2','しゅ','shu','しゅみ','Hobby','jo','shu','sha','ju','2'),
    ('3','7','Hiragana · Sh and J blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','3','しょ','sho','しょくじ','Meal','jo','sho','ju','ja','2'),
    ('3','7','Hiragana · Sh and J blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','4','じゃ','ja','じゃま','Obstacle','jo','ja','sha','ju','2'),
    ('3','7','Hiragana · Sh and J blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','5','じゅ','ju','じゅう','Ten','ju','sho','shu','sha','1'),
    ('3','7','Hiragana · Sh and J blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','6','じょ','jo','じょうず','Skillful','ja','shu','jo','sha','3'),
    ('3','18','Katakana · Sh and J blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','1','シャ','sha','シャワー','Shower','jo','sha','shu','ja','2'),
    ('3','18','Katakana · Sh and J blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','2','シュ','shu','シュート','Shot','jo','shu','sho','ju','2'),
    ('3','18','Katakana · Sh and J blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','3','ショ','sho','ショップ','Shop','sha','sho','jo','shu','2'),
    ('3','18','Katakana · Sh and J blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','4','ジャ','ja','ジャケット','Jacket','jo','sho','shu','ja','4'),
    ('3','18','Katakana · Sh and J blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','5','ジュ','ju','ジュース','Juice','jo','sho','ja','ju','4'),
    ('3','18','Katakana · Sh and J blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','6','ジョ','jo','ジョギング','Jogging','ja','ju','sho','jo','4'),
    ('3','8','Hiragana · Ch and N blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','1','ちゃ','cha','おちゃ','Tea','nyu','cho','chu','cha','4'),
    ('3','8','Hiragana · Ch and N blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','2','ちゅ','chu','ちゅうい','Caution','chu','cha','nyo','nyu','1'),
    ('3','8','Hiragana · Ch and N blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','3','ちょ','cho','ちょっと','A little','cha','cho','nyo','nya','2'),
    ('3','8','Hiragana · Ch and N blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','4','にゃ','nya','にゃん','Meow','nya','cha','chu','nyu','1'),
    ('3','8','Hiragana · Ch and N blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','5','にゅ','nyu','にゅうがく','School entry','nyu','chu','cha','nya','1'),
    ('3','8','Hiragana · Ch and N blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','6','にょ','nyo','にょきにょき','Sprouting up','chu','nyu','nyo','cho','3'),
    ('3','19','Katakana · Ch and N blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','1','チャ','cha','チャイ','Tea with spices','cha','nyu','nyo','cho','1'),
    ('3','19','Katakana · Ch and N blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','2','チュ','chu','チューブ','Tube','cha','chu','nyu','nya','2'),
    ('3','19','Katakana · Ch and N blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','3','チョ','cho','チョコ','Chocolate','nya','nyo','cho','nyu','3'),
    ('3','19','Katakana · Ch and N blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','4','ニャ','nya','ニャー','Meow','nyu','cho','cha','nya','4'),
    ('3','19','Katakana · Ch and N blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','5','ニュ','nyu','ニュース','News','cha','nyu','nya','chu','2'),
    ('3','19','Katakana · Ch and N blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','6','ニョ','nyo','ニョキニョキ','Sprouting up','nya','chu','nyu','nyo','4'),
    ('3','9','Hiragana · H and B blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','1','ひゃ','hya','ひゃく','Hundred','byo','hyo','byu','hya','4'),
    ('3','9','Hiragana · H and B blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','2','ひゅ','hyu','ひゅう','Wind whistling','bya','hyu','byu','byo','2'),
    ('3','9','Hiragana · H and B blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','3','ひょ','hyo','ひょう','Chart','bya','byu','hyo','hya','3'),
    ('3','9','Hiragana · H and B blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','4','びゃ','bya','さんびゃく','Three hundred','hyu','byo','bya','byu','3'),
    ('3','9','Hiragana · H and B blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','5','びゅ','byu','びゅう','Gusting sound','bya','hyu','hyo','byu','4'),
    ('3','9','Hiragana · H and B blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','6','びょ','byo','びょういん','Hospital','bya','byo','hya','hyo','2'),
    ('3','20','Katakana · H and B blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','1','ヒャ','hya','ヒャク','Hundred','hya','hyu','byo','hyo','1'),
    ('3','20','Katakana · H and B blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','2','ヒュ','hyu','ヒューマン','Human','byo','hya','hyu','bya','3'),
    ('3','20','Katakana · H and B blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','3','ヒョ','hyo','ヒョウ','Chart','hyu','bya','hyo','byu','3'),
    ('3','20','Katakana · H and B blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','4','ビャ','bya','サンビャク','Three hundred','byo','hyu','hyo','bya','4'),
    ('3','20','Katakana · H and B blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','5','ビュ','byu','ビュッフェ','Buffet','bya','byu','byo','hyu','2'),
    ('3','20','Katakana · H and B blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','6','ビョ','byo','ビョウイン','Hospital','hyu','hya','byu','byo','4'),
    ('3','10','Hiragana · P and M blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','1','ぴゃ','pya','ろっぴゃく','Six hundred','pya','myu','myo','pyo','1'),
    ('3','10','Hiragana · P and M blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','2','ぴゅ','pyu','ぴゅう','Whoosh','mya','myu','pyu','pya','3'),
    ('3','10','Hiragana · P and M blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','3','ぴょ','pyo','ぴょん','Hop','pyo','myo','pyu','pya','1'),
    ('3','10','Hiragana · P and M blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','4','みゃ','mya','みゃく','Pulse','pya','pyu','myo','mya','4'),
    ('3','10','Hiragana · P and M blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','5','みゅ','myu','みゅーじっく','Music','pya','myu','pyo','myo','2'),
    ('3','10','Hiragana · P and M blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','6','みょ','myo','みょうじ','Family name','myu','myo','pyo','pyu','2'),
    ('3','21','Katakana · P and M blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','1','ピャ','pya','ロッピャク','Six hundred','pya','myu','myo','mya','1'),
    ('3','21','Katakana · P and M blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','2','ピュ','pyu','コンピューター','Computer','myu','pyu','pyo','myo','2'),
    ('3','21','Katakana · P and M blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','3','ピョ','pyo','ピョン','Hop','mya','myu','myo','pyo','4'),
    ('3','21','Katakana · P and M blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','4','ミャ','mya','ミャク','Pulse','myo','mya','pyu','pyo','2'),
    ('3','21','Katakana · P and M blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','5','ミュ','myu','ミュージック','Music','myu','mya','myo','pyu','1'),
    ('3','21','Katakana · P and M blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','6','ミョ','myo','ミョウジ','Family name','pya','myo','pyo','myu','2'),
    ('3','11','Hiragana · R blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','1','りゃ','rya','りゃく','Abbreviation','ryo','rya','ryu','gi','2'),
    ('3','11','Hiragana · R blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','2','りゅ','ryu','りゅう','Dragon','rya','ryu','zo','ryo','2'),
    ('3','11','Hiragana · R blends','Combine an i-row kana with small ゃ, ゅ or ょ. Read the pair in one beat.','3','りょ','ryo','りょこう','Travel','ryu','ryo','rya','nya','2'),
    ('3','22','Katakana · R blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat. The example uses katakana for reading practice.','1','リャ','rya','リャク','Abbreviation','ryu','ryo','nya','rya','4'),
    ('3','22','Katakana · R blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','2','リュ','ryu','リュック','Backpack','rya','bi','ryo','ryu','4'),
    ('3','22','Katakana · R blends','Combine an i-row kana with small ャ, ュ or ョ. Read the pair in one beat.','3','リョ','ryo','リョウ','Name Ryo','ryo','ryu','rya','bu','1'),
    ('3','23','Small っ and ッ','Hold the following consonant for one extra beat. Compare さか (slope) with さっか (writer).','1','さっか','sakka','さっか','Writer','saka','sakka','sakae','sanka','2'),
    ('3','23','Small っ and ッ','Hold the following consonant for one extra beat. Compare さか (slope) with さっか (writer).','2','きって','kitte','きって','Stamp','kitte','kite','kitene','kire','1'),
    ('3','23','Small っ and ッ','Hold the following consonant for one extra beat. Compare さか (slope) with さっか (writer).','3','いっぱい','ippai','いっぱい','Full','ippai','ipai','ippan','itai','1'),
    ('3','23','Small っ and ッ','Hold the following consonant for one extra beat. Compare さか (slope) with さっか (writer).','4','カップ','kappu','カップ','Cup','kapu','kippu','kappu','kappā','3'),
    ('3','23','Small っ and ッ','Hold the following consonant for one extra beat. Compare さか (slope) with さっか (writer).','5','ベッド','beddo','ベッド','Bed','bedo','betto','bēdo','beddo','4'),
    ('3','23','Small っ and ッ','Hold the following consonant for one extra beat. Compare さか (slope) with さっか (writer).','6','バッグ','baggu','バッグ','Bag','bagu','bakku','bāgu','baggu','4'),
    ('3','24','Long vowels in hiragana','Hold a long vowel for two beats. An extra う often lengthens o and い often lengthens e. A bar over a vowel marks length here.','1','おばあさん','obāsan','おばあさん','Grandmother','obasan','obāsan','obāsama','obāchan','2'),
    ('3','24','Long vowels in hiragana','Hold a long vowel for two beats. An extra う often lengthens o and い often lengthens e. A bar over a vowel marks length here.','2','おじいさん','ojīsan','おじいさん','Grandfather','ojīsan','ojisan','ojīchan','ojīsama','1'),
    ('3','24','Long vowels in hiragana','Hold a long vowel for two beats. An extra う often lengthens o and い often lengthens e. A bar over a vowel marks length here.','3','くうき','kūki','くうき','Air','kuki','kūkei','kūgi','kūki','4'),
    ('3','24','Long vowels in hiragana','Hold a long vowel for two beats. An extra う often lengthens o and い often lengthens e. A bar over a vowel marks length here.','4','せんせい','sensē','せんせい','Teacher','sense','sensai','sensē','senshū','3'),
    ('3','24','Long vowels in hiragana','Hold a long vowel for two beats. An extra う often lengthens o and い often lengthens e. A bar over a vowel marks length here.','5','おとうさん','otōsan','おとうさん','Father','otosan','otōto','okāsan','otōsan','4'),
    ('3','24','Long vowels in hiragana','Hold a long vowel for two beats. An extra う often lengthens o and い often lengthens e. A bar over a vowel marks length here.','6','おおきい','ōkii','おおきい','Big','ōkii','okii','ōki','ōkī','1'),
    ('3','25','Long vowels in katakana','The mark ー adds one beat to the preceding vowel. Compare ビル (building) with ビール (beer).','1','カード','kādo','カード','Card','kado','kādo','kāto','kato','2'),
    ('3','25','Long vowels in katakana','The mark ー adds one beat to the preceding vowel. Compare ビル (building) with ビール (beer).','2','チーズ','chīzu','チーズ','Cheese','chizu','chīsu','chisu','chīzu','4'),
    ('3','25','Long vowels in katakana','The mark ー adds one beat to the preceding vowel. Compare ビル (building) with ビール (beer).','3','スープ','sūpu','スープ','Soup','supu','sūpa','sūpu','sūbu','3'),
    ('3','25','Long vowels in katakana','The mark ー adds one beat to the preceding vowel. Compare ビル (building) with ビール (beer).','4','ケーキ','kēki','ケーキ','Cake','keki','kēgi','kēki','keiki','3'),
    ('3','25','Long vowels in katakana','The mark ー adds one beat to the preceding vowel. Compare ビル (building) with ビール (beer).','5','コート','kōto','コート','Coat','koto','kotō','kōdo','kōto','4'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','1','ファ','fa','ファン','Fan','ti','fe','wi','fa','4'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','2','フィ','fi','フィルム','Film','ti','di','fe','fi','4'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','3','フェ','fe','カフェ','Café','wi','fa','fe','ti','3'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','4','フォ','fo','フォーク','Fork','va','wi','fo','fi','3'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','5','ティ','ti','ティー','Tea','fo','we','ti','fe','3'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','6','ディ','di','ディスク','Disc','fa','fo','ti','di','4'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','7','ウィ','wi','ウィンドウ','Window','va','fe','di','wi','4'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','8','ウェ','we','ウェブ','Web','fe','di','fo','we','4'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','9','ウォ','wo','ウォーター','Water','fa','wo','va','fe','2'),
    ('3','26','Loanword sounds','Small vowel kana let katakana represent additional sounds in loanwords. Read each pair as one beat.','10','ヴァ','va','ヴァイオリン','Violin','ti','di','fi','va','4');

START TRANSACTION;
SET @fid = (SELECT id FROM courses WHERE code='FUNDAMENTALS');
INSERT INTO lessons(course_id,lesson_number,title)
SELECT @fid, t.num, t.name FROM
(SELECT 1 num,'Hiragana' name UNION ALL SELECT 2,'Katakana' UNION ALL SELECT 3,'Special Sounds') t
LEFT JOIN lessons l ON l.course_id=@fid AND l.lesson_number=t.num WHERE l.id IS NULL;

INSERT INTO sections(lesson_id,section_type,title,sort_order)
SELECT l.id,'KANA',k.heading,k.section_no FROM nori_kana_seed k
JOIN lessons l ON l.course_id=@fid AND l.lesson_number=k.lesson_no
LEFT JOIN sections s ON s.lesson_id=l.id AND s.sort_order=k.section_no
WHERE k.pos=1 AND s.id IS NULL;

INSERT INTO activities(section_id,activity_type,title,description,estimated_minutes,sort_order)
SELECT s.id,t.kind,CONCAT(t.prefix,s.title),k.tip,CEIL(k.amount/t.num),t.num
FROM (SELECT lesson_no,section_no,MAX(tip) tip,COUNT(*) amount FROM nori_kana_seed
    GROUP BY lesson_no,section_no) k
JOIN lessons l ON l.course_id=@fid AND l.lesson_number=k.lesson_no
JOIN sections s ON s.lesson_id=l.id AND s.sort_order=k.section_no AND s.section_type='KANA'
CROSS JOIN (SELECT 1 num,'STUDY' kind,'Learn · ' prefix UNION ALL SELECT 2,'PRACTICE','Practice · ') t
LEFT JOIN activities a ON a.section_id=s.id AND a.sort_order=t.num WHERE a.id IS NULL;

UPDATE activities a JOIN sections s ON a.section_id=s.id
JOIN lessons l ON s.lesson_id=l.id AND l.course_id=@fid
JOIN nori_kana_seed k ON k.lesson_no=l.lesson_number AND k.section_no=s.sort_order AND k.pos=1
SET a.description=k.tip WHERE s.section_type='KANA' AND a.activity_type='STUDY' AND a.description IS NULL;

INSERT INTO cards(activity_id,title,estimated_minutes,sort_order)
SELECT a.id,CONCAT(IF(a.activity_type='STUDY','Learn ','Read '),k.glyph),
IF(a.activity_type='STUDY',1.00,0.50),k.pos
FROM nori_kana_seed k JOIN lessons l ON l.course_id=@fid AND l.lesson_number=k.lesson_no
JOIN sections s ON s.lesson_id=l.id AND s.sort_order=k.section_no AND s.section_type='KANA'
JOIN activities a ON a.section_id=s.id AND ((a.sort_order=1 AND a.activity_type='STUDY') OR
    (a.sort_order=2 AND a.activity_type='PRACTICE'))
LEFT JOIN cards existing ON existing.activity_id=a.id AND existing.sort_order=k.pos
WHERE existing.id IS NULL;

DROP TEMPORARY TABLE IF EXISTS nori_pairs;
CREATE TEMPORARY TABLE nori_pairs AS
SELECT k.*, sc.id study_id, pc.id practice_id FROM nori_kana_seed k
JOIN lessons l ON l.course_id=@fid AND l.lesson_number=k.lesson_no
JOIN sections s ON s.lesson_id=l.id AND s.sort_order=k.section_no AND s.section_type='KANA'
JOIN activities sa ON sa.section_id=s.id AND sa.sort_order=1 AND sa.activity_type='STUDY'
JOIN activities pa ON pa.section_id=s.id AND pa.sort_order=2 AND pa.activity_type='PRACTICE'
JOIN cards sc ON sc.activity_id=sa.id AND sc.sort_order=k.pos
JOIN cards pc ON pc.activity_id=pa.id AND pc.sort_order=k.pos;

INSERT INTO kana_content(card_id,character_text,reading,example_word,example_meaning)
SELECT k.study_id,k.glyph,k.sound,k.sample_word,k.gloss FROM nori_pairs k
LEFT JOIN kana_content kc ON kc.card_id=k.study_id WHERE kc.card_id IS NULL;

INSERT INTO practice_questions(card_id,target_learning_card_id,question_text,explanation)
SELECT k.practice_id,k.study_id,CONCAT('How do you read ',k.glyph,'?'),
CONCAT(k.glyph,' is read ',k.sound,'. ',k.tip) FROM nori_pairs k
LEFT JOIN practice_questions q ON q.card_id=k.practice_id WHERE q.card_id IS NULL;

INSERT INTO practice_options(practice_card_id,option_text,is_correct)
SELECT k.practice_id,ELT(t.num,k.a,k.b,k.c,k.d),t.num=k.answer_no FROM nori_pairs k
CROSS JOIN (SELECT 1 num UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4) t
LEFT JOIN practice_options o ON o.practice_card_id=k.practice_id WHERE o.id IS NULL
ORDER BY k.practice_id,t.num;

-- Publish only if the linked data, including pre-existing pilot rows, is complete.
SELECT COUNT(*) INTO @ready FROM (
    SELECT k.study_id FROM nori_pairs k
    JOIN kana_content kc ON kc.card_id=k.study_id AND BINARY kc.character_text=BINARY k.glyph
    AND BINARY kc.reading=BINARY k.sound
    JOIN practice_questions q ON q.card_id=k.practice_id AND q.target_learning_card_id=k.study_id
    JOIN practice_options o ON o.practice_card_id=q.card_id
    GROUP BY k.study_id,k.sound
    HAVING COUNT(*)=4 AND COUNT(DISTINCT BINARY o.option_text)=4 AND SUM(o.is_correct)=1
    AND SUM(o.is_correct AND BINARY o.option_text=BINARY k.sound)=1
) checked_pairs;
UPDATE lessons SET published=TRUE WHERE course_id=@fid AND lesson_number IN (1,2,3) AND @ready=235;
COMMIT;
SELECT @ready AS verified_pairs, IF(@ready=235,'Ready','Check existing pilot data') AS result;
DROP TEMPORARY TABLE nori_pairs;
DROP TEMPORARY TABLE nori_kana_seed;

use nori;
