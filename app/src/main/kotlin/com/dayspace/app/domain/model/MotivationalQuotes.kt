package com.dayspace.app.domain.model

enum class QuoteCategory(val labelVi: String, val labelEn: String) {
    MOTIVATION("Động lực", "Motivation"),
    DISCIPLINE("Kỷ luật", "Discipline"),
    MINDSET("Tư duy", "Mindset"),
    PEACE("Bình an", "Peace")
}

data class MotivationalQuote(
    val text: String,
    val author: String,
    val category: QuoteCategory = QuoteCategory.DISCIPLINE
)

data class ReflectionPrompt(
    val questionVi: String,
    val questionEn: String,
    val hintVi: String,
    val hintEn: String,
    val timeSlot: String // "MORNING", "AFTERNOON", "EVENING", "ANY"
)

object MotivationalQuotes {
    val quotes: List<MotivationalQuote> = listOf(
        // Discipline & Compounding (Warren Buffett, Charlie Munger, James Clear, Jim Rohn)
        MotivationalQuote("Quy tắc số 1: Không bao giờ để mất tiền. Quy tắc số 2: Không bao giờ quên quy tắc số 1.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Giá cả là thứ bạn trả. Giá trị là thứ bạn nhận được.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Hãy sợ hãi khi người khác tham lam, và hãy tham lam khi người khác sợ hãi.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Khoản đầu tư tốt nhất bạn có thể thực hiện là đầu tư vào chính bản thân mình.", "Warren Buffett", QuoteCategory.MOTIVATION),
        MotivationalQuote("Mất 20 năm để xây dựng danh tiếng, nhưng chỉ mất 5 phút để hủy hoại nó. Nếu bạn nghĩ về điều đó, bạn sẽ làm mọi thứ khác đi.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Rủi ro đến từ việc bạn không biết mình đang làm gì.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Ai đó đang ngồi dưới bóng mát hôm nay vì ai đó đã trồng một cái cây từ rất lâu rồi.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Cơ hội không đến thường xuyên. Khi trời mưa vàng, hãy mang xô ra hứng chứ đừng mang cái đê.", "Warren Buffett", QuoteCategory.MOTIVATION),
        MotivationalQuote("Bạn không cần phải làm những điều phi thường để có được kết quả phi thường.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Sự khác biệt giữa người thành công và người thực sự thành công là người thực sự thành công nói 'Không' với hầu hết mọi thứ.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Thị trường chứng khoán là công cụ chuyển tiền từ người thiếu kiên nhẫn sang người kiên nhẫn.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Chỉ khi thủy triều rút xuống, bạn mới biết ai đang bơi mà không mặc đồ.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Đừng tiết kiệm những gì còn lại sau khi chi tiêu, hãy chi tiêu những gì còn lại sau khi đã tiết kiệm.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Thời gian là bạn của những doanh nghiệp tuyệt vời và là kẻ thù của những doanh nghiệp tầm thường.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Hãy trung thực với bản thân, giữ kỷ luật mỗi ngày và để lãi kép làm phần việc còn lại.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Mua một công ty tuyệt vời với mức giá hợp lý còn tốt hơn nhiều so với mua một công ty bình thường với mức giá rẻ.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Bạn chỉ cần làm đúng rất ít điều trong đời miễn là bạn không làm quá nhiều điều sai lầm.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Hãy vây quanh mình bởi những người giỏi hơn bạn. Bạn sẽ tự nhiên đi theo hướng của họ.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Đọc 500 trang mỗi ngày. Kiến thức hoạt động giống như lãi kép vậy.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Sự chân thành là món quà rất đắt giá. Đừng mong đợi nó từ những người rẻ tiền.", "Warren Buffett", QuoteCategory.MINDSET),
        MotivationalQuote("Nếu bạn không tìm được cách kiếm tiền ngay cả khi đang ngủ, bạn sẽ phải làm việc cho đến hết đời.", "Warren Buffett", QuoteCategory.MOTIVATION),
        MotivationalQuote("Thói quen giống như sợi xích: ban đầu quá nhẹ để cảm nhận, cho đến khi quá nặng để phá vỡ.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Người khôn ngoan làm ngay từ đầu những gì kẻ dại dột làm ở phút cuối.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Kiên nhẫn, kỷ luật và tư duy độc lập quan trọng hơn chỉ số IQ rất nhiều.", "Warren Buffett", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Thước đo thành công thực sự là có bao nhiêu người bạn thực sự yêu thương bạn.", "Warren Buffett", QuoteCategory.PEACE),
        MotivationalQuote("Tất cả những gì tôi muốn biết là nơi tôi sẽ chết, để tôi không bao giờ đến đó.", "Charlie Munger", QuoteCategory.MINDSET),
        MotivationalQuote("Hãy dành mỗi ngày để cố gắng thông minh hơn một chút so với lúc bạn thức dậy.", "Charlie Munger", QuoteCategory.MINDSET),
        MotivationalQuote("Kỷ luật là cầu nối giữa mục tiêu và thành tựu.", "Jim Rohn", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Đừng đếm từng ngày, hãy làm cho mỗi ngày đều đáng giá.", "Muhammad Ali", QuoteCategory.MOTIVATION),
        MotivationalQuote("Thành công là tổng hòa của những nỗ lực nhỏ bé được lặp đi lặp lại ngày qua ngày.", "Robert Collier", QuoteCategory.DISCIPLINE),

        // Motivation & Action
        MotivationalQuote("Cách tốt nhất để bắt đầu là ngừng nói và bắt đầu làm.", "Walt Disney", QuoteCategory.MOTIVATION),
        MotivationalQuote("Thời gian của bạn có hạn, đừng lãng phí nó để sống cuộc đời của người khác.", "Steve Jobs", QuoteCategory.MOTIVATION),
        MotivationalQuote("Hãy cứ khát khao, hãy cứ dại khờ.", "Steve Jobs", QuoteCategory.MOTIVATION),
        MotivationalQuote("Mọi thứ dường như luôn bất khả thi cho đến khi nó được hoàn thành.", "Nelson Mandela", QuoteCategory.MOTIVATION),
        MotivationalQuote("Tôi không sợ người luyện tập 10.000 cú đá một lần, tôi chỉ sợ người luyện tập 1 cú đá 10.000 lần.", "Lý Tiểu Long", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Bạn không cần phải vĩ đại để bắt đầu, nhưng bạn phải bắt đầu để trở nên vĩ đại.", "Zig Ziglar", QuoteCategory.MOTIVATION),
        MotivationalQuote("Khó khăn không phải để đánh gục bạn, mà để bạn nhận ra sức mạnh thật sự của mình.", "Khuyết danh", QuoteCategory.MOTIVATION),
        MotivationalQuote("Hành trình vạn dặm bắt đầu từ một bước chân đầu tiên.", "Lão Tử", QuoteCategory.MOTIVATION),
        MotivationalQuote("Đừng chờ đợi cơ hội hoàn hảo. Hãy nắm lấy khoảnh khắc hiện tại và làm cho nó trở nên hoàn hảo.", "Khuyết danh", QuoteCategory.MOTIVATION),
        MotivationalQuote("Một năm nữa kể từ hôm nay, bạn sẽ ước rằng giá như mình đã bắt đầu từ hôm nay.", "Karen Lamb", QuoteCategory.MOTIVATION),
        MotivationalQuote("Ngã bảy lần, đứng dậy tám lần.", "Ngạn ngữ Nhật Bản", QuoteCategory.MOTIVATION),
        MotivationalQuote("Năng lượng và sự bền bỉ có thể chinh phục mọi thứ.", "Benjamin Franklin", QuoteCategory.MOTIVATION),

        // Mindset & Growth
        MotivationalQuote("Bạn không đạt được tầm cao của mục tiêu, bạn rơi xuống mức độ của hệ thống thói quen mình xây dựng.", "James Clear", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Chỉ cần tốt hơn 1% mỗi ngày, sau một năm bạn sẽ tốt hơn gấp 37 lần.", "James Clear", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Trí tưởng tượng quan trọng hơn kiến thức. Kiến thức có giới hạn, còn trí tưởng tượng bao trùm cả thế giới.", "Albert Einstein", QuoteCategory.MINDSET),
        MotivationalQuote("Ai chưa từng mắc sai lầm nghĩa là chưa từng thử điều gì mới.", "Albert Einstein", QuoteCategory.MINDSET),
        MotivationalQuote("Đừng để ngày hôm qua chiếm quá nhiều thời gian của ngày hôm nay.", "Will Rogers", QuoteCategory.MINDSET),
        MotivationalQuote("Cách bạn làm một việc nhỏ là cách bạn làm mọi việc lớn.", "T. Harv Eker", QuoteCategory.DISCIPLINE),
        MotivationalQuote("Người giàu mua thời gian. Người nghèo bán thời gian.", "Naval Ravikant", QuoteCategory.MINDSET),
        MotivationalQuote("Khát vọng là bản hợp đồng bạn ký với chính mình để không hạnh phúc cho đến khi đạt được thứ bạn muốn.", "Naval Ravikant", QuoteCategory.MINDSET),
        MotivationalQuote("Hãy học cách bán, hãy học cách xây dựng. Nếu làm được cả hai, bạn sẽ không thể bị ngăn cản.", "Naval Ravikant", QuoteCategory.MOTIVATION),
        MotivationalQuote("Chất lượng cuộc sống của bạn phụ thuộc vào chất lượng những câu hỏi bạn tự hỏi bản thân mỗi ngày.", "Tony Robbins", QuoteCategory.MINDSET),

        // Peace & Mindfulness
        MotivationalQuote("Thở vào, tôi biết mình đang thở vào. Thở ra, tôi mỉm cười với khoảnh khắc hiện tại.", "Thiền sư Thích Nhất Hạnh", QuoteCategory.PEACE),
        MotivationalQuote("Không có con đường dẫn đến hạnh phúc. Hạnh phúc chính là con đường.", "Thiền sư Thích Nhất Hạnh", QuoteCategory.PEACE),
        MotivationalQuote("Bình an đến từ bên trong. Đừng tìm kiếm nó ở bên ngoài.", "Đức Phật", QuoteCategory.PEACE),
        MotivationalQuote("Hạnh phúc không phải là thứ có sẵn. Nó đến từ chính hành động của bạn.", "Đức Dalai Lama", QuoteCategory.PEACE),
        MotivationalQuote("Chúng ta đau khổ trong trí tưởng tượng nhiều hơn là trong thực tế.", "Seneca", QuoteCategory.PEACE),
        MotivationalQuote("Khi bạn thức dậy vào buổi sáng, hãy nghĩ xem thật quý giá biết bao khi được sống, được thở, được suy nghĩ và được yêu thương.", "Marcus Aurelius", QuoteCategory.PEACE),
        MotivationalQuote("Bạn có quyền lực đối với tâm trí mình — chứ không phải những sự kiện bên ngoài. Nhận ra điều này, bạn sẽ tìm thấy sức mạnh.", "Marcus Aurelius", QuoteCategory.PEACE),
        MotivationalQuote("Giữa kích thích và phản ứng luôn có một khoảng trống. Trong khoảng trống đó là quyền lựa chọn cách phản ứng của chúng ta.", "Viktor Frankl", QuoteCategory.PEACE),
        MotivationalQuote("Đừng so sánh chương 1 của mình với chương 20 của người khác.", "Khuyết danh", QuoteCategory.PEACE),
        MotivationalQuote("Chậm lại một nhịp không phải là tụt lại phía sau, mà là để nhìn rõ con đường mình đang đi.", "Khuyết danh", QuoteCategory.PEACE),
        MotivationalQuote("Biết đủ là giàu có. Kiên trì là sức mạnh.", "Lão Tử", QuoteCategory.PEACE),
        MotivationalQuote("Mỗi buổi tối hãy tự hỏi: Hôm nay mình đã tử tế với bản thân và với ai đó chưa?", "Khuyết danh", QuoteCategory.PEACE),
        MotivationalQuote("Hãy giữ tâm trí tĩnh lặng như mặt hồ, mọi câu trả lời rồi sẽ tự hiện ra.", "Khuyết danh", QuoteCategory.PEACE)
    )

    val reflectionPrompts: List<ReflectionPrompt> = listOf(
        ReflectionPrompt(
            questionVi = "Hôm nay bạn đã làm gì khiến bản thân thấy tự hào dù chỉ một chút?",
            questionEn = "What did you do today that made you feel even a little proud?",
            hintVi = "Ghi lại một khoảnh khắc nhỏ vào Quyển vở Nhật ký nhé.",
            hintEn = "Jot down a small moment in your Journal Notebook.",
            timeSlot = "EVENING"
        ),
        ReflectionPrompt(
            questionVi = "Ngày mới bắt đầu rồi — một việc quan trọng nhất hôm nay bạn muốn hoàn thành là gì?",
            questionEn = "A new day begins — what is the one key thing you want to finish today?",
            hintVi = "Chỉ cần chọn 1 điều rõ ràng, không cần quá nhiều.",
            hintEn = "Pick just one clear focus.",
            timeSlot = "MORNING"
        ),
        ReflectionPrompt(
            questionVi = "Sáng nay bạn đang cảm thấy năng lượng của mình thế nào?",
            questionEn = "How is your energy feeling this morning?",
            hintVi = "Uống một cốc nước và dành 2 phút viết ra suy nghĩ đầu ngày.",
            hintEn = "Drink some water and take 2 minutes to write your morning thoughts.",
            timeSlot = "MORNING"
        ),
        ReflectionPrompt(
            questionVi = "Nếu hôm nay chỉ làm được đúng một việc để tiến gần hơn tới mục tiêu, đó là việc gì?",
            questionEn = "If you could do only one thing today toward your goal, what would it be?",
            hintVi = "Ưu tiên việc tạo ra giá trị lớn nhất.",
            hintEn = "Prioritize what creates the highest impact.",
            timeSlot = "MORNING"
        ),
        ReflectionPrompt(
            questionVi = "Nửa ngày đã trôi qua — bạn có đang dành thời gian cho điều thực sự quan trọng không?",
            questionEn = "Half the day is gone — are you spending time on what truly matters?",
            hintVi = "Tạm dừng 30 giây hít thở sâu và sắp xếp lại nhịp độ.",
            hintEn = "Pause for 30 seconds, breathe, and reset your pace.",
            timeSlot = "AFTERNOON"
        ),
        ReflectionPrompt(
            questionVi = "Chiều nay có điều gì làm bạn mất tập trung hoặc tốn nhiều năng lượng không?",
            questionEn = "What drained your focus or energy this afternoon?",
            hintVi = "Nhận diện sớm để bảo vệ thời gian còn lại trong ngày.",
            hintEn = "Spot it early to protect the rest of your day.",
            timeSlot = "AFTERNOON"
        ),
        ReflectionPrompt(
            questionVi = "Bạn vừa học được điều gì mới hoặc nhận ra góc nhìn nào thú vị hôm nay?",
            questionEn = "What new thing did you learn or realize today?",
            hintVi = "Lưu lại ngay vào Quyển vở Ghi chú kẻo quên mất.",
            hintEn = "Save it in your Notes Notebook before it slips away.",
            timeSlot = "ANY"
        ),
        ReflectionPrompt(
            questionVi = "Hôm nay có khoảnh khắc nhỏ nào khiến bạn mỉm cười không?",
            questionEn = "Was there a small moment today that made you smile?",
            hintVi = "Những điều bình dị thường là thứ ở lại lâu nhất.",
            hintEn = "Simple moments often stay with us the longest.",
            timeSlot = "EVENING"
        ),
        ReflectionPrompt(
            questionVi = "Hôm nay bạn cảm thấy biết ơn điều gì hoặc ai nhất?",
            questionEn = "What or who are you most grateful for today?",
            hintVi = "Viết 1 câu biết ơn trước khi đi ngủ giúp tâm trí nhẹ nhàng hơn.",
            hintEn = "Writing one gratitude line before sleep calms the mind.",
            timeSlot = "EVENING"
        ),
        ReflectionPrompt(
            questionVi = "Nếu có thể làm lại một việc trong ngày hôm nay, bạn sẽ làm khác đi thế nào?",
            questionEn = "If you could redo one thing from today, how would you do it differently?",
            hintVi = "Không tự trách — chỉ rút kinh nghiệm nhẹ nhàng cho ngày mai.",
            hintEn = "No self-blame — just a gentle takeaway for tomorrow.",
            timeSlot = "EVENING"
        ),
        ReflectionPrompt(
            questionVi = "Hôm nay bạn đã dành bao nhiêu thời gian cho chính bản thân mình?",
            questionEn = "How much time did you give yourself today?",
            hintVi = "Nghỉ ngơi cũng là một phần của sự tiến bộ.",
            hintEn = "Rest is also part of progress.",
            timeSlot = "ANY"
        ),
        ReflectionPrompt(
            questionVi = "Có bức ảnh hay kỷ niệm nào hôm nay bạn muốn dán vào Quyển vở Nhật ký không?",
            questionEn = "Is there a photo or memory from today you want to place in your Journal?",
            hintVi = "Mở Quyển vở Nhật ký và chèn ngay một tấm ảnh kỷ niệm.",
            hintEn = "Open your Journal Notebook and attach a memory photo.",
            timeSlot = "ANY"
        ),
        ReflectionPrompt(
            questionVi = "Điều gì hôm nay tưởng khó nhưng bạn vẫn vượt qua được?",
            questionEn = "What seemed hard today that you still pushed through?",
            hintVi = "Ghi nhận nỗ lực của chính mình mỗi ngày.",
            hintEn = "Acknowledge your own effort every day.",
            timeSlot = "EVENING"
        ),
        ReflectionPrompt(
            questionVi = "Ngày mai thức dậy, bạn muốn phiên bản của mình ở trạng thái nào?",
            questionEn = "When you wake up tomorrow, what mindset do you want to carry?",
            hintVi = "Đặt một lời nhắn ngắn cho chính mình vào sáng mai.",
            hintEn = "Leave a short note for your tomorrow self.",
            timeSlot = "EVENING"
        ),
        ReflectionPrompt(
            questionVi = "Hôm nay bạn đã nói lời cảm ơn hoặc động viên ai chưa?",
            questionEn = "Did you thank or encourage someone today?",
            hintVi = "Một tin nhắn nhỏ có thể làm cả ngày của ai đó tốt đẹp hơn.",
            hintEn = "A small message can brighten someone's whole day.",
            timeSlot = "ANY"
        ),
        ReflectionPrompt(
            questionVi = "Bạn đang giữ một suy nghĩ nào trong đầu mãi chưa viết ra?",
            questionEn = "Is there a thought sitting in your head that you haven't written down yet?",
            hintVi = "Viết ra giấy giúp đầu óc nhẹ đi một nửa.",
            hintEn = "Writing it down clears half the mental clutter.",
            timeSlot = "ANY"
        )
    )

    fun quoteForSlot(dayOfYear: Int, slotIndex: Int): MotivationalQuote {
        val index = ((dayOfYear * 5) + slotIndex).mod(quotes.size)
        return quotes[index]
    }

    fun promptForHour(hourOfDay: Int, seed: Int = 0): ReflectionPrompt {
        val targetSlot = when (hourOfDay) {
            in 5..11 -> "MORNING"
            in 12..17 -> "AFTERNOON"
            else -> "EVENING"
        }
        val matching = reflectionPrompts.filter { it.timeSlot == targetSlot || it.timeSlot == "ANY" }
        val pool = matching.ifEmpty { reflectionPrompts }
        return pool[seed.mod(pool.size)]
    }
}

object Home3SamplePosts {
    val sampleMarkdownPost: String = """
        # Hướng dẫn ghi chú Markdown & ChatGPT trên Trang 3

        Trang chủ 3 hỗ trợ đầy đủ **Markdown**, **Code Block** và đọc **hội thoại ChatGPT** ngay tại chỗ.

        > Mẹo: Bạn có thể đính kèm file `.md` hoặc dán cuộc hội thoại ChatGPT vào bài đăng!

        ```kotlin
        // Ví dụ code block có nút Copy
        fun compoundInterest(principal: Double, rate: Double, years: Int): Double {
            return principal * Math.pow(1.0 + rate, years.toDouble())
        }
        ```

        ---
        You said: Làm sao để duy trì thói quen đọc sách mỗi ngày?
        ChatGPT said: Hãy bắt đầu với quy tắc 10 trang hoặc 15 phút cố định mỗi tối trước khi ngủ, đặt sách ngay cạnh gối và tắt thông báo điện thoại.
    """.trimIndent()
}
